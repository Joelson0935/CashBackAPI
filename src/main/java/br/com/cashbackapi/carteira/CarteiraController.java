package br.com.cashbackapi.carteira;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/carteiras")
@RequiredArgsConstructor
public class CarteiraController {

	private final CarteiraService carteiraService;

	@GetMapping("/{contaId}")
	public CarteiraResponse consultar(@PathVariable UUID contaId) {
		return carteiraService.consultar(contaId);
	}

}
