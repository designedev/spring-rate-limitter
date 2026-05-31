package io.github.designedev.ratelimiter.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ratelimiter")
public class RateLimiterProperties {

    private boolean enabled = true;

    private List<String> whitelist = new ArrayList<>();

    private ResponseProperties response = new ResponseProperties();

    private Map<String, PolicyProperties> policies = new LinkedHashMap<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, PolicyProperties> getPolicies() {
        return policies;
    }

    public void setPolicies(Map<String, PolicyProperties> policies) {
        this.policies = policies;
    }

    public List<String> getWhitelist() {
        return whitelist;
    }

    public void setWhitelist(List<String> whitelist) {
        this.whitelist = whitelist;
    }

    public ResponseProperties getResponse() {
        return response;
    }

    public void setResponse(ResponseProperties response) {
        this.response = response;
    }

    public enum Backend {
        LOCAL,
        REDIS
    }

    public enum RefillStyle {
        GREEDY,
        INTERVALLY
    }

    public static class ResponseProperties {

        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class PolicyProperties {

        private boolean enabled = true;

        private Backend backend = Backend.LOCAL;

        private int tokensPerConsume = 1;

        private String cacheName;

        private Duration localExpirationAfterAccess;

        private List<BandwidthProperties> bandwidths = new ArrayList<>();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Backend getBackend() {
            return backend;
        }

        public void setBackend(Backend backend) {
            this.backend = backend;
        }

        public int getTokensPerConsume() {
            return tokensPerConsume;
        }

        public void setTokensPerConsume(int tokensPerConsume) {
            this.tokensPerConsume = tokensPerConsume;
        }

        public String getCacheName() {
            return cacheName;
        }

        public void setCacheName(String cacheName) {
            this.cacheName = cacheName;
        }

        public Duration getLocalExpirationAfterAccess() {
            return localExpirationAfterAccess;
        }

        public void setLocalExpirationAfterAccess(Duration localExpirationAfterAccess) {
            this.localExpirationAfterAccess = localExpirationAfterAccess;
        }

        public List<BandwidthProperties> getBandwidths() {
            return bandwidths;
        }

        public void setBandwidths(List<BandwidthProperties> bandwidths) {
            this.bandwidths = bandwidths;
        }
    }

    public static class BandwidthProperties {

        private long capacity;

        private Long refillTokens;

        private Duration period;

        private RefillStyle refillStyle = RefillStyle.GREEDY;

        public long getCapacity() {
            return capacity;
        }

        public void setCapacity(long capacity) {
            this.capacity = capacity;
        }

        public Long getRefillTokens() {
            return refillTokens;
        }

        public void setRefillTokens(Long refillTokens) {
            this.refillTokens = refillTokens;
        }

        public Duration getPeriod() {
            return period;
        }

        public void setPeriod(Duration period) {
            this.period = period;
        }

        public RefillStyle getRefillStyle() {
            return refillStyle;
        }

        public void setRefillStyle(RefillStyle refillStyle) {
            this.refillStyle = refillStyle;
        }
    }
}
