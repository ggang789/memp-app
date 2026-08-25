package com.example.memo.config

import com.example.memo.adapter.`in`.web.AuthFilter
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class WebConfig {

    @Bean
    fun authFilterRegistration(): FilterRegistrationBean<AuthFilter> =
        FilterRegistrationBean(AuthFilter()).apply {
            addUrlPatterns("/*")
            order = 1
        }
}
