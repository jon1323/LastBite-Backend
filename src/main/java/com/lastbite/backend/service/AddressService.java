package com.lastbite.backend.service;

import com.lastbite.backend.dto.address.AddressResponse;
import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;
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

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class AddressService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String searchUrl;
    private final String searchKey;

    private static final Set<String> INVALID_KEYWORD_CODES =
            Set.of(
                    "E0005", "E0006", "E0008",
                    "E0009", "E0010", "E0011",
                    "E0012", "E0013"
            );

    public AddressService(
            ObjectMapper objectMapper,
            @Value("${juso.search.url}") String searchUrl,
            @Value("${juso.search.key}") String searchKey
    ) {
        this.objectMapper = objectMapper;
        this.searchUrl = searchUrl;
        this.searchKey = searchKey;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    // 도로명주소 검색
    public List<AddressResponse> searchAddress(String keyword) {

        // API 승인키 설정 여부 확인
        if (searchKey == null || searchKey.isBlank()) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_API_UNAVAILABLE
            );
        }

        // 검색어 검증
        validateKeyword(keyword);

        // API 요청 파라미터 구성
        MultiValueMap<String, String> params =
                new LinkedMultiValueMap<>();

        params.add("confmKey", searchKey);
        params.add("currentPage", "1");
        params.add("countPerPage", "100");
        params.add("keyword", keyword.trim());
        params.add("resultType", "json");

        String response;

        try {
            response = restClient.post()
                    .uri(searchUrl)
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

        return parseAddressResponse(response);
    }
    // API 응답 데이터 변환
    private List<AddressResponse> parseAddressResponse(
            String response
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

        if (root == null) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }

        JsonNode results = root.path("results");
        JsonNode common = results.path("common");

        String errorCode =
                common.path("errorCode").asText();

        if (!"0".equals(errorCode)) {

            if (INVALID_KEYWORD_CODES.contains(errorCode)) {
                throw new BusinessException(
                        ErrorCode.ADDRESS_INVALID_KEYWORD
                );
            }

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }

        JsonNode addresses = results.path("juso");

        List<AddressResponse> addressList =
                new ArrayList<>();

        if (!addresses.isArray()) {

            if ("0".equals(
                    common.path("totalCount").asText()
            )) {
                return addressList;
            }

            throw new BusinessException(
                    ErrorCode.ADDRESS_API_ERROR
            );
        }

        for (JsonNode address : addresses) {

            AddressResponse addressResponse =
                    new AddressResponse(
                            address.path("roadAddrPart1").asText(),
                            address.path("jibunAddr").asText(),
                            address.path("zipNo").asText(),
                            address.path("bdNm").asText(),
                            address.path("admCd").asText(),
                            address.path("rnMgtSn").asText(),
                            address.path("bdMgtSn").asText(),
                            address.path("udrtYn").asText(),
                            address.path("buldMnnm").asText(),
                            address.path("buldSlno").asText()
                    );

            addressList.add(addressResponse);
        }

        return addressList;
    }

    // 판매자가 선택한 도로명주소 검증
    public AddressResponse resolveAddress(
            String roadAddress
    ) {

        List<AddressResponse> addresses =
                searchAddress(roadAddress);

        String normalizedAddress =
                normalizeAddress(roadAddress);

        return addresses.stream()
                .filter(address ->
                        normalizeAddress(
                                address.roadAddress()
                        ).equals(normalizedAddress)
                )
                .findFirst()
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ADDRESS_NOT_FOUND
                        )
                );
    }

    // 검색어 유효성 검사
    private void validateKeyword(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }

        String value = keyword.trim();

        if (value.length() < 2
                || value.length() > 80
                || value.matches("[0-9\\s]+")
                || value.matches(".*[%=<>\\[\\]].*")
                || value.matches(".*[0-9]{11,}.*")) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }

        if (value.matches(
                "(?is).*\\b(SELECT|INSERT|UPDATE|DELETE|DROP|ALTER|CREATE|UNION|EXEC|TRUNCATE)\\b.*"
        )) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }

        int length = value.codePoints()
                .map(codePoint -> codePoint > 127 ? 2 : 1)
                .sum();

        if (length > 80) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }
    }

    // 주소 비교를 위한 공백 정리
    private String normalizeAddress(String address) {

        return address.trim()
                .replaceAll("\\s+", " ");
    }
}