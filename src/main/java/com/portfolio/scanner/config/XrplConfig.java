package com.portfolio.scanner.config;

import okhttp3.HttpUrl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.xrpl.xrpl4j.client.JsonRpcClientErrorException;
import org.xrpl.xrpl4j.client.XrplClient;

@Configuration
public class XrplConfig {

    @Value("${xrpl.network.url}")
    private String xrplUrl;

    @Value("${xrpl.network.type}")
    private String networkType;

    @Bean
    public XrplClient xrplClient() {
        // Convert WebSocket URL to HTTP for the JSON-RPC client
        String httpUrl = xrplUrl
                .replace("wss://", "https://")
                .replace("ws://", "http://");

        // Use appropriate testnet JSON-RPC URL
        if (networkType.equalsIgnoreCase("TESTNET")) {
            httpUrl = "https://s.altnet.rippletest.net:51234";
        } else if (networkType.equalsIgnoreCase("MAINNET")) {
            httpUrl = "https://xrplcluster.com";
        }

        return new XrplClient(HttpUrl.parse(httpUrl));
    }

    @Bean
    public String xrplNetworkType() {
        return networkType;
    }
}
