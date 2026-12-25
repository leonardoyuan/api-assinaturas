package com.leonardoyuan.assinaturas.assinatura;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Assinaturas")
@RestController
@RequestMapping("/assinaturas")
@RequiredArgsConstructor
public class AssinaturaController {

	private final AssinaturaService assinaturaService;

	@Operation(summary = "Cria uma assinatura",
			description = "Ela começa como PENDENTE, porque ainda não foi paga.")
	@ApiResponse(responseCode = "201", description = "Assinatura criada")
	@ApiResponse(responseCode = "400", description = "Dados inválidos",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Cliente ou plano não encontrado",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "O cliente já tem uma assinatura aberta",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public ResponseEntity<AssinaturaResponse> criar(@Valid @RequestBody CriarAssinaturaRequest request) {
		Assinatura assinatura = assinaturaService.criar(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(assinatura.getId()).toUri();
		return ResponseEntity.created(location).body(AssinaturaResponse.de(assinatura));
	}

	@Operation(summary = "Consulta uma assinatura")
	@ApiResponse(responseCode = "200", description = "Assinatura encontrada")
	@ApiResponse(responseCode = "404", description = "Assinatura não encontrada",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@GetMapping("/{id}")
	public AssinaturaResponse buscar(@PathVariable Long id) {
		return AssinaturaResponse.de(assinaturaService.buscar(id));
	}

}
