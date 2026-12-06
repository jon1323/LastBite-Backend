package com.lastbite.backend.test;

import com.lastbite.backend.dto.address.AddressResponse;
import com.lastbite.backend.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("address-test")
@RequiredArgsConstructor
public class AddressTestRunner implements CommandLineRunner {

    private final AddressService addressService;

    @Override
    public void run(String... args) {

        System.out.println("\n================================");
        System.out.println("도로명주소 API 연동 테스트 시작");
        System.out.println("================================");

        // 1. 실제 주소 검색 테스트
        List<AddressResponse> addresses =
                addressService.searchAddress("백석대학교");

        System.out.println("\n[1. 주소 검색 테스트]");
        System.out.println("검색 결과 수: " + addresses.size());

        addresses.stream()
                .limit(5)
                .forEach(address -> {
                    System.out.println("------------------------");
                    System.out.println("도로명주소: " + address.roadAddress());
                    System.out.println("지번주소: " + address.jibunAddress());
                    System.out.println("우편번호: " + address.zipCode());
                    System.out.println("건물명: " + address.buildingName());
                });

        // 2. 실제 도로명주소 검증 테스트
        AddressResponse address =
                addressService.resolveAddress(
                        "충청남도 천안시 동남구 백석대학로 1"
                );

        System.out.println("\n[2. 주소 검증 테스트]");
        System.out.println("도로명주소: " + address.roadAddress());
        System.out.println("지번주소: " + address.jibunAddress());
        System.out.println("우편번호: " + address.zipCode());
        System.out.println("건물명: " + address.buildingName());

        // 3. 좌표 API 연동에 필요한 정보 확인
        System.out.println("\n[3. 건물 식별 정보 확인]");
        System.out.println("행정구역코드: " + address.admCd());
        System.out.println("도로명코드: " + address.rnMgtSn());
        System.out.println("건물관리번호: " + address.bdMgtSn());
        System.out.println("지하여부: " + address.udrtYn());
        System.out.println("건물본번: " + address.buldMnnm());
        System.out.println("건물부번: " + address.buldSlno());

        // 필수 식별 정보 검증
        if (address.admCd().isBlank()
                || address.rnMgtSn().isBlank()
                || address.bdMgtSn().isBlank()
                || address.udrtYn().isBlank()
                || address.buldMnnm().isBlank()
                || address.buldSlno().isBlank()) {

            throw new IllegalStateException(
                    "필수 건물 식별 정보가 누락되었습니다."
            );
        }

        System.out.println("\n================================");
        System.out.println("도로명주소 API 연동 테스트 성공");
        System.out.println("================================\n");
    }
}