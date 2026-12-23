package br.com.cashbackapi.falha;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Falhas", description = "Eventos que não puderam ser processados e podem ser reenviados")
@RestController
@RequestMapping("/falhas")
@RequiredArgsConstructor
public class FalhaController {

	private final FalhaProcessamentoService falhaProcessamentoService;

	@Operation(
			summary = "Lista as falhas pendentes",
			description = "Eventos de pagamento que falharam e ainda não foram reprocessados.")
	@ApiResponse(responseCode = "200", description = "Falhas pendentes; lista vazia se não houver nenhuma")
	@GetMapping
	public List<FalhaResponse> listarPendentes() {
		return falhaProcessamentoService.listarPendentes().stream()
				.map(FalhaResponse::de)
				.toList();
	}

	@Operation(
			summary = "Reprocessa uma falha",
			description = "Envia o evento de volta ao tópico original para uma nova tentativa.")
	@ApiResponse(responseCode = "202", description = "Evento reenviado para processamento")
	@ApiResponse(
			responseCode = "404",
			description = "Falha não encontrada",
			content = @Content(
					mediaType = "application/problem+json",
					schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(
			responseCode = "409",
			description = "Falha já reprocessada",
			content = @Content(
					mediaType = "application/problem+json",
					schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping("/{id}/reprocessar")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void reprocessar(
			@Parameter(description = "Identificador da falha, obtido na listagem")
			@PathVariable UUID id) {
		falhaProcessamentoService.reprocessar(id);
	}

}
