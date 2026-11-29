package com.example.demo.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendRoutes {
    // Docker 배포에서 상세 주소를 직접 열어도 React Router가 화면을 선택할 수 있게 합니다.
    // 화면 경로만 등록하여 /api 요청과 정적 파일에는 영향을 주지 않습니다.
    @GetMapping({
            "/", "/explore", "/webtoon/{id}", "/login", "/signup", "/profile",
            "/profile/{id}", "/admin", "/board", "/board/write", "/board/{id}",
            "/board/{id}/edit", "/{path:^(?!api$|assets$)[^.]+$}"
    })
    public String showFrontend() {
        return "forward:/index.html";
    }
}
