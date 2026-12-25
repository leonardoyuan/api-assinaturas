package com.leonardoyuan.assinaturas.cliente;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClienteService {

	private final ClienteRepository clienteRepository;

	@Transactional
	public Cliente criar(CriarClienteRequest request) {
		try {
			return clienteRepository.saveAndFlush(new Cliente(request.nome(), request.email()));
		} catch (DataIntegrityViolationException ex) {
			// Os dados já foram validados, então só pode ser o e-mail repetido
			throw new EmailJaCadastradoException(ex);
		}
	}

	@Transactional(readOnly = true)
	public Cliente buscar(Long id) {
		return clienteRepository.findById(id)
				.orElseThrow(() -> new ClienteNaoEncontradoException(id));
	}

}
