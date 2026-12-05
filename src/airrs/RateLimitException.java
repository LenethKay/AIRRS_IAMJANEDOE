package airrs;

public class RateLimitException extends AppException {
    public RateLimitException(String message) {
        super(message, 429, "AI_COOLDOWN");
    }
}
