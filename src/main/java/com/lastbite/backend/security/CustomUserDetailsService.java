package com.lastbite.backend.security;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomUserDetailsService implements UserDetailsService {

    private final MemberRepository memberRepository;

    // 이메일을 이용한 회원 조회
    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "회원 정보를 찾을 수 없습니다."
                        )
                );

        return new CustomUserDetails(member);
    }

    // 회원 ID를 이용한 회원 조회
    public CustomUserDetails loadUserById(Long memberId)
            throws UsernameNotFoundException {

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "회원 정보를 찾을 수 없습니다."
                        )
                );

        return new CustomUserDetails(member);
    }
}