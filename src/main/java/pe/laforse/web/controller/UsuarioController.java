package pe.laforse.web.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.laforse.web.dto.UsuarioForm;
import pe.laforse.web.entity.Rol;
import pe.laforse.web.exception.ReglaNegocioException;
import pe.laforse.web.service.PeritoService;
import pe.laforse.web.service.UsuarioService;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final PeritoService peritoService;

    public UsuarioController(UsuarioService usuarioService, PeritoService peritoService) {
        this.usuarioService = usuarioService;
        this.peritoService = peritoService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listar());
        return "usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuario", new UsuarioForm());
        return formulario(model);
    }

    @PostMapping
    public String registrar(@Valid @ModelAttribute("usuario") UsuarioForm usuario, BindingResult result,
                            Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formulario(model);
        }
        try {
            var u = usuarioService.registrar(usuario);
            flash.addFlashAttribute("exito", "Usuario " + u.getUsername() + " creado con rol " + u.getRol().getEtiqueta() + ".");
            return "redirect:/usuarios";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) result.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            else result.reject("regla", ex.getMessage());
            return formulario(model);
        }
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try {
            var u = usuarioService.cambiarEstado(id, auth.getName());
            flash.addFlashAttribute("exito", "Usuario " + u.getUsername() + (u.isActivo() ? " activado." : " desactivado."));
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    private String formulario(Model model) {
        model.addAttribute("roles", Rol.values());
        model.addAttribute("peritos", peritoService.listarActivos());
        return "usuario-form";
    }
}
