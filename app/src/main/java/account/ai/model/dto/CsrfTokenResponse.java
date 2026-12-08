package account.ai.model.dto;

/** CSRF 令牌响应 */
public record CsrfTokenResponse(String headerName, String token) {
}
