package com.lastbite.backend.util;

import com.lastbite.backend.dto.address.CoordinateResponse;
import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;
import org.locationtech.proj4j.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class CoordinateConverter {

    private final CRSFactory crsFactory =
            new CRSFactory();

    private final CoordinateTransformFactory transformFactory =
            new CoordinateTransformFactory();

    public CoordinateResponse convert(
            String buildingCode,
            String entX,
            String entY,
            String sourceCrsCode
    ) {

        try {

            // 원본 좌표계
            CoordinateReferenceSystem sourceCrs =
                    crsFactory.createFromName(sourceCrsCode);

            // GPS 위도·경도 좌표계
            CoordinateReferenceSystem targetCrs =
                    crsFactory.createFromName("EPSG:4326");

            CoordinateTransform transform =
                    transformFactory.createTransform(
                            sourceCrs,
                            targetCrs
                    );

            double x = Double.parseDouble(entX);
            double y = Double.parseDouble(entY);

            if (!Double.isFinite(x)
                    || !Double.isFinite(y)) {

                throw new IllegalArgumentException(
                        "유효하지 않은 원본 좌표입니다."
                );
            }

            ProjCoordinate source =
                    new ProjCoordinate(x, y);

            ProjCoordinate target =
                    new ProjCoordinate();

            transform.transform(source, target);

            // EPSG:4326의 X는 경도, Y는 위도
            double longitude = target.x;
            double latitude = target.y;

            if (!Double.isFinite(latitude)
                    || !Double.isFinite(longitude)
                    || latitude < -90
                    || latitude > 90
                    || longitude < -180
                    || longitude > 180) {

                throw new IllegalArgumentException(
                        "유효하지 않은 변환 좌표입니다."
                );
            }

            return new CoordinateResponse(
                    buildingCode,
                    BigDecimal.valueOf(latitude)
                            .setScale(7, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(longitude)
                            .setScale(7, RoundingMode.HALF_UP)
            );

        } catch (RuntimeException e) {

            throw new BusinessException(
                    ErrorCode.COORDINATE_CONVERSION_ERROR
            );
        }
    }
}