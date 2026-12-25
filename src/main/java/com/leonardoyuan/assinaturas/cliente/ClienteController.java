package com.leonardoyuan.assinaturas.cliente;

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

@Tag(name = "Clientes")
@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

	private final ClienteService clienteService;

	@Operation(summary = "Cadastra um cliente")
	@ApiResponse(responseCode = "201", description = "Cliente cadastrado")
	@ApiResponse(responseCode = "400", description = "Dados inválidos",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "E-mail já cadastrado",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody CriarClienteRequest request) {
		Cliente cliente = clienteService.criar(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(cliente.getId()).toUri();
		return ResponseEntity.created(location).body(ClienteResponse.de(cliente));
	}

	@Operation(summary = "Consulta um cliente")
	@ApiResponse(responseCode = "200", description = "Cliente encontrado")
	@ApiResponse(responseCode = "404", description = "Cliente não encontrado",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@GetMapping("/{id}")
	public ClienteResponse buscar(@PathVariable Long id) {
		return ClienteResponse.de(clienteService.buscar(id));
	}

}
