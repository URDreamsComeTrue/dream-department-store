package com.mongsang.dream.mapper;

import com.mongsang.dream.domain.DreamTag;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

/**
 * DreamTag를 DB에 한국어 이름("합격 응원")으로 저장하고 읽는다.
 *
 * <p>MyBatis 기본 enum 처리는 enum 이름(SUCCESS)을 쓰는데, 문서 규칙상 DB와 API에는 화면에 보이는 이름을 쓰기로 했다.
 * application.yml의 mybatis.type-handlers-package로 자동 등록된다.
 */
@MappedTypes(DreamTag.class)
public class DreamTagTypeHandler extends BaseTypeHandler<DreamTag> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, DreamTag parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setString(i, parameter.getLabel());
    }

    @Override
    public DreamTag getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toTag(rs.getString(columnName));
    }

    @Override
    public DreamTag getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toTag(rs.getString(columnIndex));
    }

    @Override
    public DreamTag getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toTag(cs.getString(columnIndex));
    }

    private static DreamTag toTag(String label) {
        if (label == null) {
            return null;
        }
        return DreamTag.fromLabel(label)
                .orElseThrow(() -> new IllegalStateException("unknown dream tag in DB: " + label));
    }
}
