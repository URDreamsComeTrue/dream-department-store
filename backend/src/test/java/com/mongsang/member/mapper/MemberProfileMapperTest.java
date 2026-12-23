package com.mongsang.member.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class MemberProfileMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long MEMBER = 1L;

    @Autowired
    private MemberProfileMapper memberProfileMapper;

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, MEMBER);
    }

    @Test
    @DisplayName("처음 저장하면 행을 만들고, 다시 저장하면 꾸미기 값만 덮어쓰고 판매자 소식 읽은 시각은 지키지 않는다")
    void upsertProfile() {
        assertThat(memberProfileMapper.findByMemberId(MEMBER)).isEmpty();

        MemberProfile first = withAvatar(MemberProfile.defaults(MEMBER), "boy");
        memberProfileMapper.upsert(first, NOW);
        assertThat(memberProfileMapper.findByMemberId(MEMBER)).contains(first);

        memberProfileMapper.upsertSellerNewsSeenAt(MemberProfile.defaults(MEMBER), NOW.plusHours(1));
        MemberProfile second = withAvatar(first, "girl");
        memberProfileMapper.upsert(second, NOW.plusHours(2));

        MemberProfile saved = memberProfileMapper.findByMemberId(MEMBER).orElseThrow();
        assertThat(saved.avatar()).isEqualTo("girl");
        assertThat(saved.sellerNewsSeenAt()).isEqualTo(NOW.plusHours(1));
    }

    @Test
    @DisplayName("판매자 소식 읽은 시각은 행이 없으면 기본 모습으로 만들고, 있으면 시각만 바꾼다")
    void upsertSellerNewsSeenAt() {
        memberProfileMapper.upsertSellerNewsSeenAt(MemberProfile.defaults(MEMBER), NOW);
        MemberProfile created = memberProfileMapper.findByMemberId(MEMBER).orElseThrow();
        assertThat(created.avatar()).isEqualTo("sleepy");
        assertThat(created.sellerNewsSeenAt()).isEqualTo(NOW);

        memberProfileMapper.upsert(withAvatar(created, "boy"), NOW);
        memberProfileMapper.upsertSellerNewsSeenAt(MemberProfile.defaults(MEMBER), NOW.plusDays(1));

        MemberProfile saved = memberProfileMapper.findByMemberId(MEMBER).orElseThrow();
        assertThat(saved.avatar()).isEqualTo("boy");
        assertThat(saved.sellerNewsSeenAt()).isEqualTo(NOW.plusDays(1));
    }

    @Test
    @DisplayName("닉네임을 바꾸고, 없는 회원이면 0행")
    void updateNickname() {
        assertThat(memberMapper.updateNickname(MEMBER, "별지기")).isEqualTo(1);
        assertThat(memberMapper.findById(MEMBER)).map(Member::getNickname).contains("별지기");
        assertThat(memberMapper.updateNickname(999L, "없음")).isZero();
        assertThat(memberMapper.findById(999L)).isEmpty();
    }

    private static MemberProfile withAvatar(MemberProfile p, String avatar) {
        return new MemberProfile(
                p.memberId(),
                avatar,
                p.hair(),
                p.hairColor(),
                p.skinTone(),
                p.eyeColor(),
                p.outfit(),
                p.outfitDetail(),
                p.accessory(),
                p.guideNpc(),
                p.selectedConstellation(),
                p.sellerNewsSeenAt());
    }
}
