
package com.lastbite.backend.service;

import com.lastbite.backend.dto.address.AddressResponse;
import com.lastbite.backend.dto.address.CoordinateRequest;
import com.lastbite.backend.dto.address.CoordinateResponse;
import com.lastbite.backend.dto.address.KakaoAddressRequest;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import com.lastbite.backend.util.AddressConverter;
import com.lastbite.backend.util.CoordinateConverter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class CoordinateService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    private final AddressConverter addressConverter;
    private final CoordinateConverter coordinateConverter;

    private final String coordinateUrl;
    private final String coordinateKey;
    private final String sourceCrs;


    public CoordinateService(
            ObjectMapper objectMapper,
            AddressConverter addressConverter,
            CoordinateConverter coordinateConverter,

            @Value("${juso.coordinate.url}")
            String coordinateUrl,

            @Value("${juso.coordinate.key}")
            String coordinateKey,

            @Value("${juso.coordinate.source-crs}")
            String sourceCrs
    ) {

        this.objectMapper = objectMapper;
        this.addressConverter = addressConverter;
        this.coordinateConverter = coordinateConverter;

        this.coordinateUrl = coordinateUrl;
        this.coordinateKey = coordinateKey;
        this.sourceCrs = sourceCrs;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }


    // 1. 카카오 주소 데이터를 이용한 좌표 조회
    public CoordinateResponse getCoordinate(
            KakaoAddressRequest kakaoRequest
    ) {

        CoordinateRequest request =
                addressConverter.convert(kakaoRequest);

        return fetchCoordinate(request);
    }


    // 2. 검증된 도로명주소 정보를 이용한 좌표 조회
    public CoordinateResponse getCoordinate(
            AddressResponse address
    ) {

        CoordinateRequest request =
                new CoordinateRequest(
                        address.admCd(),
                        address.rnMgtSn(),
                        address.udrtYn(),
                        address.buldMnnm(),
                        address.buldSlno(),
                        address.bdMgtSn()
                );

        return fetchCoordinate(request);
    }


    // 3. 좌표 조회 공통 처리
    private CoordinateResponse fetchCoordinate(
            CoordinateRequest request
    ) {

        validateConfiguration();

        String response = requestCoordinate(request);

        return parseCoordinateResponse(
                response,
                request
        );
    }


    // 4. 좌표 API 설정 확인
    private void validateConfiguration() {

        if (coordinateUrl == null
                || coordinateUrl.isBlank()
                || coordinateKey == null
                || coordinateKey.isBlank()
                || sourceCrs == null
                || sourceCrs.isBlank()) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_UNAVAILABLE
            );
        }
    }


    // 5. 행정안전부 좌표 제공 API 호출
    private String requestCoordinate(
            CoordinateRequest request
    ) {

        MultiValueMap<String, String> params =
                new LinkedMultiValueMap<>();

        params.add("confmKey", coordinateKey);
        params.add("admCd", request.admCd());
        params.add("rnMgtSn", request.rnMgtSn());
        params.add("udrtYn", request.udrtYn());
        params.add("buldMnnm", request.buldMnnm());
        params.add("buldSlno", request.buldSlno());
        params.add("resultType", "json");

        try {

            return restClient.post()
                    .uri(coordinateUrl)
                    .contentType(
                            MediaType.APPLICATION_FORM_URLENCODED
                    )
                    .body(params)
                    .retrieve()
                    .body(String.class);

        } catch (ResourceAccessException e) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_UNAVAILABLE
            );

        } catch (RestClientException e) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }
    }


    // 6. 좌표 API 응답 데이터 분석
    private CoordinateResponse parseCoordinateResponse(
            String response,
            CoordinateRequest request
    ) {

        if (response == null || response.isBlank()) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }

        JsonNode root;

        try {

            root = objectMapper.readTree(response);

        } catch (Exception e) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }

        if (root == null || !root.isObject()) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }

        JsonNode results = root.path("results");
        JsonNode common = results.path("common");

        String errorCode =
                common.path("errorCode").asText();


        // API 정상 처리 여부 확인
        if (!"0".equals(errorCode)) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }


        // 좌표 검색 결과 확인
        JsonNode juso = results.path("juso");

        if (!juso.isArray() || juso.isEmpty()) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_COORDINATE_NOT_FOUND
            );
        }


        // 요청한 건물과 일치하는 응답 검색
        for (JsonNode address : juso) {

            String buildingCode =
                    address.path("bdMgtSn").asText();


            // 건물관리번호 검증
            if (!request.bdMgtSn().equals(buildingCode)) {
                continue;
            }


            // 주소 식별정보 추가 검증
            if (!request.admCd().equals(
                    address.path("admCd").asText())

                    || !request.rnMgtSn().equals(
                    address.path("rnMgtSn").asText())

                    || !request.udrtYn().equals(
                    address.path("udrtYn").asText())

                    || !request.buldMnnm().equals(
                    address.path("buldMnnm").asText())

                    || !request.buldSlno().equals(
                    address.path("buldSlno").asText())) {

                continue;
            }


            // 원본 좌표 추출
            String entX =
                    address.path("entX").asText();

            String entY =
                    address.path("entY").asText();


            // 좌표 데이터 검증
            if (entX.isBlank() || entY.isBlank()) {

                throw new BusinessException(
                        ErrorCode.ADDRESS_COORDINATE_NOT_FOUND
                );
            }


            // 원본 좌표 → GPS 위도·경도 변환
            return coordinateConverter.convert(
                    buildingCode,
                    entX,
                    entY,
                    sourceCrs
            );
        }


        // 일치하는 건물 정보가 없는 경우
        throw new BusinessException(
                ErrorCode.ADDRESS_COORDINATE_NOT_FOUND
        );
    }
}
