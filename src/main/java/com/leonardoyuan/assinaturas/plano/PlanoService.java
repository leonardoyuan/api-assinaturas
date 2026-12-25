package com.leonardoyuan.assinaturas.plano;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanoService {

	private final PlanoRepository planoRepository;

	@Transactional
	public Plano criar(CriarPlanoRequest request) {
		return planoRepository.save(new Plano(request.nome(), request.preco()));
	}

	@Transactional(readOnly = true)
	public Plano buscar(Long id) {
		return planoRepository.findById(id)
				.orElseThrow(() -> new PlanoNaoEncontradoException(id));
	}

	@Transactional(readOnly = true)
	public List<Plano> listar() {
		return planoRepository.findAllByOrderByPreco();
	}

}
