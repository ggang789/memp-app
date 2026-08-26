package com.example.memo.adapter.`in`.web

import jakarta.servlet.Filter
import jakarta.servlet.FilterChain
import jakarta.servlet.ServletRequest
import jakarta.servlet.ServletResponse
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
class AuthFilter : Filter {

    private val whitelist = listOf(
        "/login.html",
        "/css/",
        "/js/",
        "/api/totp/verify",
        "/api/totp/setup",  // 로그인 전 초기 QR 설정에도 접근 가능해야 한다
        "/h2-console",
        "/favicon.ico",
    )

    override fun doFilter(request: ServletRequest, response: ServletResponse, chain: FilterChain) {
        val req = request as HttpServletRequest
        val res = response as HttpServletResponse
        val path = req.requestURI

        if (isAllowed(path)) {
            chain.doFilter(request, response)
            return
        }

        val authenticated = req.getSession(false)?.getAttribute("authenticated") == true
        if (!authenticated) {
            if (req.getHeader("Accept")?.contains("text/html") == true) {
                res.sendRedirect("/login.html")
            } else {
                res.sendError(HttpServletResponse.SC_UNAUTHORIZED)
            }
            return
        }

        chain.doFilter(request, response)
    }

    private fun isAllowed(path: String): Boolean =
        whitelist.any { path.startsWith(it) }
}
