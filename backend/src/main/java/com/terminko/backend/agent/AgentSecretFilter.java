package com.terminko.backend.agent;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AgentSecretFilter extends OncePerRequestFilter {
    private final AgentProperties props;
    public AgentSecretFilter(AgentProperties props){
        this.props=props;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String provided=request.getHeader("X-Agent-Secret");
        boolean ok=provided!=null && MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                props.webhookSecret().getBytes(StandardCharsets.UTF_8)
        );

        if(!ok){
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        filterChain.doFilter(request,response);
    }
}
