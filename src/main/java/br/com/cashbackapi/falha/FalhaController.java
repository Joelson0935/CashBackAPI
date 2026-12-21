package br.com.cashbackapi.falha;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/falhas")
@RequiredArgsConstructor
public class FalhaController {

	private final FalhaProcessamentoService falhaProcessamentoService;

	@GetMapping
	public List<FalhaResponse> listarPendentes() {
		return falhaProcessamentoService.listarPendentes().stream()
				.map(FalhaResponse::de)
				.toList();
	}

	@PostMapping("/{id}/reprocessar")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void reprocessar(@PathVariable UUID id) {
		falhaProcessamentoService.reprocessar(id);
	}

}
