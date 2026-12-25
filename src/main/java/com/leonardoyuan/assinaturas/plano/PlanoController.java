package com.leonardoyuan.assinaturas.plano;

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
import java.util.List;

@Tag(name = "Planos")
@RestController
@RequestMapping("/planos")
@RequiredArgsConstructor
public class PlanoController {

	private final PlanoService planoService;

	@Operation(summary = "Cria um plano mensal")
	@ApiResponse(responseCode = "201", description = "Plano criado")
	@ApiResponse(responseCode = "400", description = "Dados inválidos",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public ResponseEntity<PlanoResponse> criar(@Valid @RequestBody CriarPlanoRequest request) {
		Plano plano = planoService.criar(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(plano.getId()).toUri();
		return ResponseEntity.created(location).body(PlanoResponse.de(plano));
	}

	@Operation(summary = "Consulta um plano")
	@ApiResponse(responseCode = "200", description = "Plano encontrado")
	@ApiResponse(responseCode = "404", description = "Plano não encontrado",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@GetMapping("/{id}")
	public PlanoResponse buscar(@PathVariable Long id) {
		return PlanoResponse.de(planoService.buscar(id));
	}

	@Operation(summary = "Lista os planos, do mais barato ao mais caro")
	@ApiResponse(responseCode = "200", description = "Lista de planos")
	@GetMapping
	public List<PlanoResponse> listar() {
		return planoService.listar().stream().map(PlanoResponse::de).toList();
	}

}
