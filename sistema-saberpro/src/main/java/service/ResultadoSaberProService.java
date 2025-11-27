package service;

import entity.ResultadoSaberPro;
import repository.ResultadoSaberProRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ResultadoSaberProService {

    @Autowired
    private ResultadoSaberProRepository resultadoRepository;

    public List<ResultadoSaberPro> obtenerTodosResultados() {
        return resultadoRepository.findAll();
    }

    public Optional<ResultadoSaberPro> obtenerResultadoPorId(Long id) {
        return resultadoRepository.findById(id);
    }

    public ResultadoSaberPro guardarResultado(ResultadoSaberPro resultado) {
        return resultadoRepository.save(resultado);
    }

    public void eliminarResultado(Long id) {
        resultadoRepository.deleteById(id);
    }

    public List<ResultadoSaberPro> obtenerResultadosPorEstudianteId(Long estudianteId) {
        return resultadoRepository.findByEstudianteId(estudianteId);
    }

    public Optional<ResultadoSaberPro> obtenerResultadoPorDocumentoEstudiante(String documento) {
        return resultadoRepository.findByEstudianteNumeroDocumento(documento);
    }

    public List<ResultadoSaberPro> obtenerResultadosPorTipoPrueba(String tipoPrueba) {
        return resultadoRepository.findByTipoPruebaOrderByPuntajeDesc(tipoPrueba);
    }

    public Double obtenerPromedioPorTipoPrueba(String tipoPrueba) {
        return resultadoRepository.findPromedioPuntajeByTipoPrueba(tipoPrueba);
    }

    public long contarTotalResultados() {
        return resultadoRepository.count();
    }

    public long contarEstudiantesConResultado() {
        return resultadoRepository.findAll().stream()
                .map(resultado -> resultado.getEstudiante().getId())
                .distinct()
                .count();
    }

    public List<Object[]> obtenerTop10Resultados() {
        // Implementación para obtener top 10 resultados
        return resultadoRepository.findByTipoPruebaOrderByPuntajeDesc("SABER_PRO")
                .stream()
                .limit(10)
                .map(resultado -> new Object[]{
                    resultado.getEstudiante().getPrimerNombre() + " " + resultado.getEstudiante().getPrimerApellido(),
                    resultado.getPuntajeGlobal(),
                    resultado.getTipoPrueba()
                })
                .toList();
    }
}
