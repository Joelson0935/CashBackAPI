package br.com.cashbackapi.carteira;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Carteiras", description = "Saldo e extrato de cashback por conta")
@RestController
@RequestMapping("/carteiras")
@RequiredArgsConstructor
public class CarteiraController {

	private final CarteiraService carteiraService;

	@Operation(
			summary = "Consulta a carteira de cashback",
			description = "Mostra o saldo acumulado e os lançamentos, do mais recente para o mais antigo.")
	@ApiResponse(responseCode = "200", description = "Carteira encontrada")
	@ApiResponse(
			responseCode = "404",
			description = "A conta ainda não recebeu cashback",
			content = @Content(
					mediaType = "application/problem+json",
					schema = @Schema(implementation = ProblemDetail.class)))
	@GetMapping("/{contaId}")
	public CarteiraResponse consultar(
			@Parameter(description = "Mesma conta usada no pagamento", example = "7b1e5a52-6c1b-4a7e-9f53-0d2f6a1c8e11")
			@PathVariable UUID contaId) {
		return carteiraService.consultar(contaId);
	}

}
