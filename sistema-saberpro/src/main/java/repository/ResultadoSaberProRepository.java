package repository;


import entity.ResultadoSaberPro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ResultadoSaberProRepository extends JpaRepository<ResultadoSaberPro, Long> {
    List<ResultadoSaberPro> findByEstudianteId(Long estudianteId);
    Optional<ResultadoSaberPro> findByEstudianteNumeroDocumento(String numeroDocumento);
    
    @Query("SELECT r FROM ResultadoSaberPro r WHERE r.tipoPrueba = :tipoPrueba ORDER BY r.puntajeGlobal DESC")
    List<ResultadoSaberPro> findByTipoPruebaOrderByPuntajeDesc(String tipoPrueba);
    
    @Query("SELECT AVG(r.puntajeGlobal) FROM ResultadoSaberPro r WHERE r.tipoPrueba = :tipoPrueba")
    Double findPromedioPuntajeByTipoPrueba(String tipoPrueba);
}