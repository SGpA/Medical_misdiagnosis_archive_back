package com.example.demo.config;

import com.example.demo.document_and_entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
public class LoginUserInterceptor implements HandlerInterceptor {

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
        // 컨트롤러의 메소드가 실행된 '후', 화면(view)이 렌더링되기 '전'에 실행됩니다.
        // 이 시점에는 세션이 이미 안정적으로 준비된 상태입니다.
        if (modelAndView != null) {
            HttpSession session = request.getSession(false); // 세션이 없으면 새로 만들지 않고 null 반환
            if (session != null) {
                User loginUser = (User) session.getAttribute("loginUser");
                if (loginUser != null) {
                    modelAndView.addObject("loginUser", loginUser);
                }
            }
        }
    }
}