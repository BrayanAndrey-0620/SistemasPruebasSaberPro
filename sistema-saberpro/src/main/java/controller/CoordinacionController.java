package controller;


import entity.Estudiante;
import entity.ResultadoSaberPro;
import service.BeneficioService;
import service.EstudianteService;
import service.ResultadoSaberProService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

@Controller
@RequestMapping("/coordinacion")
public class CoordinacionController {

    @Autowired
    private EstudianteService estudianteService;

    @Autowired
    private ResultadoSaberProService resultadoService;

    @Autowired
    private BeneficioService beneficioService;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        // Estadísticas para el dashboard
        long totalEstudiantes = estudianteService.contarTotalEstudiantes();
        long totalResultados = resultadoService.contarTotalResultados();
        Double promedioPro = resultadoService.obtenerPromedioPorTipoPrueba("SABER_PRO");
        Double promedioTyT = resultadoService.obtenerPromedioPorTipoPrueba("SABER_TT");
        
        model.addAttribute("totalEstudiantes", totalEstudiantes);
        model.addAttribute("totalResultados", totalResultados);
        model.addAttribute("promedioPro", promedioPro != null ? String.format("%.2f", promedioPro) : "N/A");
        model.addAttribute("promedioTyT", promedioTyT != null ? String.format("%.2f", promedioTyT) : "N/A");
        
        return "coordinacion/dashboard";
    }

    // 🔧 CRUD ESTUDIANTES

    @GetMapping("/estudiantes")
    public String listarEstudiantes(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<Estudiante> estudiantes = estudianteService.obtenerTodosEstudiantes();
        model.addAttribute("estudiantes", estudiantes);
        return "coordinacion/estudiantes";
    }

    @GetMapping("/estudiantes/nuevo")
    public String mostrarFormularioNuevoEstudiante(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        Estudiante estudiante = new Estudiante();
        // Establecer valores por defecto
        estudiante.setTipoDocumento("CC");
        model.addAttribute("estudiante", estudiante);
        return "coordinacion/estudiante-form";
    }

    @PostMapping("/estudiantes/guardar")
    public String guardarEstudiante(@ModelAttribute Estudiante estudiante, 
                                   HttpSession session,
                                   Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        try {
            // Validar que el número de documento no exista (excepto en edición)
            if (estudiante.getId() == null) {
                Optional<Estudiante> existente = estudianteService.buscarPorDocumento(estudiante.getNumeroDocumento())
                        .stream().findFirst();
                if (existente.isPresent()) {
                    model.addAttribute("error", "Ya existe un estudiante con este número de documento");
                    return "coordinacion/estudiante-form";
                }
            }
            
            estudianteService.guardarEstudiante(estudiante);
            return "redirect:/coordinacion/estudiantes?success=true";
        } catch (Exception e) {
            model.addAttribute("error", "Error al guardar el estudiante: " + e.getMessage());
            return "coordinacion/estudiante-form";
        }
    }

    @GetMapping("/estudiantes/editar/{id}")
    public String mostrarFormularioEditarEstudiante(@PathVariable Long id, HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        Optional<Estudiante> estudiante = estudianteService.obtenerEstudiantePorId(id);
        if (estudiante.isPresent()) {
            model.addAttribute("estudiante", estudiante.get());
            return "coordinacion/estudiante-form";
        }
        return "redirect:/coordinacion/estudiantes";
    }

    @GetMapping("/estudiantes/eliminar/{id}")
    public String eliminarEstudiante(@PathVariable Long id, HttpSession session) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        estudianteService.eliminarEstudiante(id);
        return "redirect:/coordinacion/estudiantes";
    }

    // 📊 GESTIÓN DE RESULTADOS

    @GetMapping("/resultados")
    public String listarResultados(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<ResultadoSaberPro> resultados = resultadoService.obtenerTodosResultados();
        
        // Calcular estadísticas
        long resultadosPro = resultados.stream()
                .filter(r -> "SABER_PRO".equals(r.getTipoPrueba()))
                .count();
        
        long resultadosTyT = resultados.stream()
                .filter(r -> "SABER_TT".equals(r.getTipoPrueba()))
                .count();
        
        Double promedioGlobal = resultados.stream()
                .mapToInt(ResultadoSaberPro::getPuntajeGlobal)
                .average()
                .orElse(0.0);
        
        model.addAttribute("resultados", resultados);
        model.addAttribute("resultadosPro", resultadosPro);
        model.addAttribute("resultadosTyT", resultadosTyT);
        model.addAttribute("promedioGlobal", promedioGlobal);
        
        return "coordinacion/resultados";
    }

    @GetMapping("/resultados/nuevo")
    public String mostrarFormularioNuevoResultado(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<Estudiante> estudiantes = estudianteService.obtenerTodosEstudiantes();
        ResultadoSaberPro resultado = new ResultadoSaberPro();
        resultado.setFechaExamen(LocalDate.now());
        
        model.addAttribute("resultado", resultado);
        model.addAttribute("estudiantes", estudiantes);
        model.addAttribute("tiposPrueba", List.of("SABER_PRO", "SABER_TT"));
        
        return "coordinacion/resultado-form";
    }
    
 // Método para procesar guardado de resultado (mejorado)
    @PostMapping("/resultados/guardar")
    public String guardarResultado(@ModelAttribute ResultadoSaberPro resultado, 
                                  HttpSession session,
                                  Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        try {
            // Validar puntajes mínimos
            if ("SABER_TT".equals(resultado.getTipoPrueba()) && resultado.getPuntajeGlobal() < 80) {
                model.addAttribute("error", "Para Saber T&T el puntaje mínimo es 80 puntos");
                return cargarDatosFormulario(model);
            }
            
            if ("SABER_PRO".equals(resultado.getTipoPrueba()) && resultado.getPuntajeGlobal() < 120) {
                model.addAttribute("error", "Para Saber Pro el puntaje mínimo es 120 puntos");
                return cargarDatosFormulario(model);
            }
            
            // Calcular niveles automáticamente
            resultado.setNivelGlobal(calcularNivel(resultado.getPuntajeGlobal(), resultado.getTipoPrueba()));
            resultado.setNivelComunicacionEscrita(calcularNivelCompetencia(resultado.getComunicacionEscrita()));
            resultado.setNivelRazonamientoCuantitativo(calcularNivelCompetencia(resultado.getRazonamientoCuantitativo()));
            resultado.setNivelLecturaCritica(calcularNivelCompetencia(resultado.getLecturaCritica()));
            resultado.setNivelCompetenciasCiudadanas(calcularNivelCompetencia(resultado.getCompetenciasCiudadanas()));
            resultado.setNivelIngles(calcularNivelCompetencia(resultado.getIngles()));
            
            if (resultado.getFormulacionProyectos() != null) {
                resultado.setNivelFormulacionProyectos(calcularNivelCompetencia(resultado.getFormulacionProyectos()));
            }
            if (resultado.getPensamientoCientifico() != null) {
                resultado.setNivelPensamientoCientifico(calcularNivelCompetencia(resultado.getPensamientoCientifico()));
            }
            if (resultado.getDisenoSoftware() != null) {
                resultado.setNivelDisenoSoftware(calcularNivelCompetencia(resultado.getDisenoSoftware()));
            }
            
            resultadoService.guardarResultado(resultado);
            return "redirect:/coordinacion/resultados?success=true";
            
        } catch (Exception e) {
            model.addAttribute("error", "Error al guardar el resultado: " + e.getMessage());
            return cargarDatosFormulario(model);
        }
    }
    
 // Método para mostrar formulario de edición
    @GetMapping("/resultados/editar/{id}")
    public String mostrarFormularioEditarResultado(@PathVariable Long id, HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        Optional<ResultadoSaberPro> resultadoOpt = resultadoService.obtenerResultadoPorId(id);
        if (resultadoOpt.isPresent()) {
            List<Estudiante> estudiantes = estudianteService.obtenerTodosEstudiantes();
            
            model.addAttribute("resultado", resultadoOpt.get());
            model.addAttribute("estudiantes", estudiantes);
            model.addAttribute("tiposPrueba", List.of("SABER_PRO", "SABER_TT"));
            
            return "coordinacion/resultado-form";
        }
        
        return "redirect:/coordinacion/resultados";
    }
    
 // Método para ver detalle de resultado
    @GetMapping("/resultados/detalle/{id}")
    public String verDetalleResultado(@PathVariable Long id, HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        Optional<ResultadoSaberPro> resultadoOpt = resultadoService.obtenerResultadoPorId(id);
        if (resultadoOpt.isPresent()) {
            ResultadoSaberPro resultado = resultadoOpt.get();
            
            // Calcular beneficio
            if ("SABER_TT".equals(resultado.getTipoPrueba())) {
                resultado.setBeneficio(beneficioService.calcularBeneficioSaberTyt(resultado.getPuntajeGlobal()));
            } else {
                resultado.setBeneficio(beneficioService.calcularBeneficioSaberPro(resultado.getPuntajeGlobal()));
            }
            
            model.addAttribute("resultado", resultado);
            return "coordinacion/resultado-detalle";
        }
        
        return "redirect:/coordinacion/resultados";
    }
    
 // Método para eliminar resultado
    @GetMapping("/resultados/eliminar/{id}")
    public String eliminarResultado(@PathVariable Long id, HttpSession session) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        resultadoService.eliminarResultado(id);
        return "redirect:/coordinacion/resultados?deleted=true";
    }

    // 📈 INFORMES

    @GetMapping("/informes/alumnos")
    public String informeAlumnos(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<Estudiante> estudiantes = estudianteService.obtenerTodosEstudiantes();
        model.addAttribute("estudiantes", estudiantes);
        return "coordinacion/informe-alumnos";
    }

    @GetMapping("/informes/detallado")
    public String informeDetallado(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<ResultadoSaberPro> resultados = resultadoService.obtenerTodosResultados();
        model.addAttribute("resultados", resultados);
        return "coordinacion/informe-detallado";
    }

 // Método para el informe de beneficios (completo con estadísticas)
    @GetMapping("/informes/beneficios")
    public String informeBeneficios(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<ResultadoSaberPro> resultados = resultadoService.obtenerTodosResultados();
        
        // Calcular beneficios para cada resultado
        resultados.forEach(resultado -> {
            if ("SABER_TT".equals(resultado.getTipoPrueba())) {
                resultado.setBeneficio(beneficioService.calcularBeneficioSaberTyt(resultado.getPuntajeGlobal()));
            } else {
                resultado.setBeneficio(beneficioService.calcularBeneficioSaberPro(resultado.getPuntajeGlobal()));
            }
        });
        
        // Calcular estadísticas
        long totalEstudiantes = estudianteService.contarTotalEstudiantes();
        long estudiantesConResultados = resultados.stream().map(r -> r.getEstudiante().getId()).distinct().count();
        
        // Estadísticas Saber Pro
        long beneficiosProExcelente = resultados.stream()
                .filter(r -> "SABER_PRO".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() > 241)
                .count();
        
        long beneficiosProMuyBueno = resultados.stream()
                .filter(r -> "SABER_PRO".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() >= 211 && r.getPuntajeGlobal() <= 240)
                .count();
        
        long beneficiosProBueno = resultados.stream()
                .filter(r -> "SABER_PRO".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() >= 180 && r.getPuntajeGlobal() <= 210)
                .count();
        
        long aprobadosPro = resultados.stream()
                .filter(r -> "SABER_PRO".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() >= 120)
                .count();
        
        // Estadísticas Saber T&T
        long beneficiosTyTExcelente = resultados.stream()
                .filter(r -> "SABER_TT".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() > 171)
                .count();
        
        long beneficiosTyTMuyBueno = resultados.stream()
                .filter(r -> "SABER_TT".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() >= 151 && r.getPuntajeGlobal() <= 170)
                .count();
        
        long beneficiosTyTBueno = resultados.stream()
                .filter(r -> "SABER_TT".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() >= 120 && r.getPuntajeGlobal() <= 150)
                .count();
        
        long aprobadosTyT = resultados.stream()
                .filter(r -> "SABER_TT".equals(r.getTipoPrueba()) && r.getPuntajeGlobal() >= 80)
                .count();
        
        // Impacto económico
        long becas100 = resultados.stream()
                .filter(r -> r.getBeneficio() != null && r.getBeneficio().getPorcentajeBeca() == 100.0)
                .count();
        
        long becas50 = resultados.stream()
                .filter(r -> r.getBeneficio() != null && r.getBeneficio().getPorcentajeBeca() == 50.0)
                .count();
        
        long totalExonerados = resultados.stream()
                .filter(r -> r.getBeneficio() != null && r.getBeneficio().getNotaAsignada() != null)
                .count();
        
        long estudiantesConBeneficios = resultados.stream()
                .filter(r -> r.getBeneficio() != null && 
                            (r.getBeneficio().getNotaAsignada() != null || r.getBeneficio().getPorcentajeBeca() > 0))
                .count();
        
        long estudiantesAprobados = resultados.stream()
                .filter(r -> r.getBeneficio() != null && r.getBeneficio().isAprobado())
                .count();
        
        double porcentajeBeneficios = estudiantesConResultados > 0 ? 
                (estudiantesConBeneficios * 100.0) / estudiantesConResultados : 0.0;
        
        // Agregar datos al modelo
        model.addAttribute("resultados", resultados);
        model.addAttribute("totalEstudiantes", totalEstudiantes);
        model.addAttribute("estudiantesConBeneficios", estudiantesConBeneficios);
        model.addAttribute("estudiantesAprobados", estudiantesAprobados);
        model.addAttribute("porcentajeBeneficios", String.format("%.1f", porcentajeBeneficios));
        
        model.addAttribute("beneficiosProExcelente", beneficiosProExcelente);
        model.addAttribute("beneficiosProMuyBueno", beneficiosProMuyBueno);
        model.addAttribute("beneficiosProBueno", beneficiosProBueno);
        model.addAttribute("aprobadosPro", aprobadosPro);
        
        model.addAttribute("beneficiosTyTExcelente", beneficiosTyTExcelente);
        model.addAttribute("beneficiosTyTMuyBueno", beneficiosTyTMuyBueno);
        model.addAttribute("beneficiosTyTBueno", beneficiosTyTBueno);
        model.addAttribute("aprobadosTyT", aprobadosTyT);
        
        model.addAttribute("becas100", becas100);
        model.addAttribute("becas50", becas50);
        model.addAttribute("totalExonerados", totalExonerados);
        
        return "coordinacion/informe-beneficios";
    }

    @GetMapping("/informes/estadisticas")
    public String informeEstadisticas(HttpSession session, Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        // Estadísticas detalladas
        Long totalEstudiantes = estudianteService.contarTotalEstudiantes();
        Long estudiantesConResultado = resultadoService.contarEstudiantesConResultado();
        Double promedioPro = resultadoService.obtenerPromedioPorTipoPrueba("SABER_PRO");
        Double promedioTyT = resultadoService.obtenerPromedioPorTipoPrueba("SABER_TT");
        
        List<Object[]> topResultados = resultadoService.obtenerTop10Resultados();
        
        model.addAttribute("totalEstudiantes", totalEstudiantes);
        model.addAttribute("estudiantesConResultado", estudiantesConResultado);
        model.addAttribute("promedioPro", promedioPro);
        model.addAttribute("promedioTyT", promedioTyT);
        model.addAttribute("topResultados", topResultados);
        
        return "coordinacion/informe-estadisticas";
    }

    // 🔍 BÚSQUEDAS

    @GetMapping("/buscar")
    public String buscarEstudiantes(@RequestParam String criterio, 
                                   @RequestParam String valor, 
                                   HttpSession session, 
                                   Model model) {
        if (!validarSesionCoordinacion(session)) {
            return "redirect:/";
        }
        
        List<Estudiante> estudiantes;
        
        switch (criterio) {
            case "documento":
                estudiantes = estudianteService.buscarPorDocumento(valor);
                break;
            case "apellido":
                estudiantes = estudianteService.buscarPorApellido(valor);
                break;
            case "nombre":
                estudiantes = estudianteService.buscarPorNombre(valor);
                break;
            case "registro":
                estudiantes = estudianteService.buscarPorRegistro(valor);
                break;
            default:
                estudiantes = estudianteService.obtenerTodosEstudiantes();
        }
        
        model.addAttribute("estudiantes", estudiantes);
        model.addAttribute("criterio", criterio);
        model.addAttribute("valor", valor);
        
        return "coordinacion/estudiantes";
    }

    // 🛡️ MÉTODOS AUXILIARES

    private boolean validarSesionCoordinacion(HttpSession session) {
        return session.getAttribute("rol") != null && 
               "COORDINACION".equals(session.getAttribute("rol"));
    }

    private String calcularNivel(Integer puntaje, String tipoPrueba) {
        if (puntaje == null) return "N/A";
        
        if ("SABER_TT".equals(tipoPrueba)) {
            if (puntaje >= 191) return "Nivel 4";
            else if (puntaje >= 156) return "Nivel 3";
            else if (puntaje >= 126) return "Nivel 2";
            else return "Nivel 1";
        } else {
            // Para competencias individuales
            if (puntaje >= 191) return "Nivel 4";
            else if (puntaje >= 156) return "Nivel 3";
            else if (puntaje >= 126) return "Nivel 2";
            else return "Nivel 1";
        }
    }
    
 // Método auxiliar para cargar datos del formulario
    private String cargarDatosFormulario(Model model) {
        List<Estudiante> estudiantes = estudianteService.obtenerTodosEstudiantes();
        model.addAttribute("estudiantes", estudiantes);
        model.addAttribute("tiposPrueba", List.of("SABER_PRO", "SABER_TT"));
        return "coordinacion/resultado-form";
    }

    // Método para calcular nivel de competencia
    private String calcularNivelCompetencia(Integer puntaje) {
        if (puntaje == null) return null;
        return calcularNivel(puntaje, "COMPETENCIA");
    }
}
