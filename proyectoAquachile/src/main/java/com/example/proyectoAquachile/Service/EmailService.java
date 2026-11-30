package com.example.proyectoAquachile.Service;

import com.example.proyectoAquachile.Model.Candidato;
import com.example.proyectoAquachile.Model.SolicitudEvaluacion;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String remitente;
    private final FichaPdfService fichaPdfService;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String remitente,
            FichaPdfService fichaPdfService) {
        this.mailSender = mailSender;
        this.remitente = remitente;
        this.fichaPdfService = fichaPdfService;
    }

    public void enviarCodigoVerificacion(String destinatario, String nombreCompleto, String codigo) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

            helper.setFrom(remitente, "AquaChile · Gestión Psicolaboral");
            helper.setTo(destinatario);
            helper.setSubject("Código de verificación: " + codigo + " - AquaChile");

            String html = """
                    <div style="font-family: Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 24px; border: 1px solid #e0e8ee; border-radius: 12px;">
                      <h2 style="color: #102c42; margin-top: 0;">Verifica tu correo en AquaChile</h2>
                      <p style="color: #486277;">Hola <strong>%s</strong>,</p>
                      <p style="color: #486277;">Usa el siguiente código de 6 dígitos para activar tu cuenta. Expira en 10 minutos:</p>
                      <div style="background: #f4f7f9; border: 1px solid #d8e4ea; border-radius: 8px; padding: 16px; text-align: center; margin: 20px 0;">
                        <span style="font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #16758f;">%s</span>
                      </div>
                      <p style="color: #8294a4; font-size: 12px;">Si no solicitaste este registro, puedes ignorar este mensaje.</p>
                    </div>
                    """.formatted(nombreCompleto, codigo);

            helper.setText(html, true);
            mailSender.send(mensaje);
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new RuntimeException("No se pudo enviar el correo vía Gmail SMTP: " + e.getMessage(), e);
        }
    }

    /** 1. Correo al registrarse el candidato (Portal Externo o Interno) */
    @Async
    public void notificarRegistroCandidato(Candidato candidato, String cargoPostula, boolean esExterno) {
        if (candidato == null || candidato.getCorreo() == null || candidato.getCorreo().isBlank()) return;

        String origenTexto = esExterno
                ? "a través de nuestro Portal de Postulantes"
                : "en nuestra Plataforma Interna de Selección";
        String cargo = (cargoPostula != null && !cargoPostula.isBlank())
                ? cargoPostula
                : (candidato.getCargoPostula() != null ? candidato.getCargoPostula() : "Cargo postulado");

        String asunto = "Confirmación de registro en proceso de selección - AquaChile";
        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px; border: 1px solid #e0e8ee; border-radius: 12px;">
                  <h2 style="color: #102c42; margin-top: 0;">¡Registro realizado con éxito!</h2>
                  <p style="color: #486277;">Hola <strong>%s</strong>,</p>
                  <p style="color: #486277;">Te confirmamos que tu registro %s para el cargo de <strong>%s</strong> ha sido recibido correctamente.</p>
                  <p style="color: #486277;">Por favor, espera la respuesta de nuestro <strong>Analista de Selección</strong>, quien revisará tus antecedentes y te notificará cuando tu postulación avance a la siguiente etapa.</p>
                  <p style="color: #8294a4; font-size: 12px; margin-top: 24px;">Atentamente,<br/>AquaChile · Gestión Psicolaboral</p>
                </div>
                """.formatted(
                escaparHtml(candidato.getNombre()),
                origenTexto,
                escaparHtml(cargo)
        );

        enviarCorreoConAdjuntoOpcional(candidato.getCorreo(), asunto, html, null);
    }

    /** 2. Correo cuando el Analista crea la Solicitud de Evaluación (adjunta Ficha PDF) */
    @Async
    public void notificarSolicitudCreadaPorAnalista(SolicitudEvaluacion solicitud) {
        if (solicitud == null || solicitud.getCandidato() == null) return;
        Candidato candidato = solicitud.getCandidato();
        if (candidato.getCorreo() == null || candidato.getCorreo().isBlank()) return;

        FichaPdfService.FichaPdfGenerada pdf = null;
        try {
            pdf = fichaPdfService.generarYGuardarFichaPdf(candidato.getId());
        } catch (Exception ex) {
            log.warn("[MAIL] No se pudo generar Ficha PDF en etapa de solicitud para candidato {}: {}", candidato.getId(), ex.getMessage());
        }

        String cargo = solicitud.getCargo() != null ? solicitud.getCargo() : candidato.getCargoPostula();
        String asunto = "Tu solicitud fue revisada por el analista - AquaChile";
        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px; border: 1px solid #e0e8ee; border-radius: 12px;">
                  <h2 style="color: #102c42; margin-top: 0;">Avance en tu proceso de selección</h2>
                  <p style="color: #486277;">Hola <strong>%s</strong>,</p>
                  <p style="color: #486277;">Te informamos que nuestro <strong>Analista de Selección</strong> ya revisó tu solicitud (#%d) para el cargo de <strong>%s</strong> y la derivó a evaluación psicolaboral.</p>
                  <p style="color: #486277;">En este momento debes esperar la respuesta del <strong>Evaluador</strong>. Adjunto a este correo encontrarás tu <strong>Ficha de Candidato</strong> actualizada hasta esta etapa.</p>
                  <p style="color: #8294a4; font-size: 12px; margin-top: 24px;">Atentamente,<br/>AquaChile · Gestión Psicolaboral</p>
                </div>
                """.formatted(
                escaparHtml(candidato.getNombre()),
                solicitud.getId(),
                escaparHtml(cargo != null ? cargo : "Cargo postulado")
        );

        enviarCorreoConAdjuntoOpcional(candidato.getCorreo(), asunto, html, pdf);
    }

    /** 3. Correo cuando el Evaluador finaliza la solicitud (adjunta Ficha PDF completa con IA + Evaluación) */
    @Async
    public void notificarEvaluacionFinalizada(SolicitudEvaluacion solicitud) {
        if (solicitud == null || solicitud.getCandidato() == null) return;
        Candidato candidato = solicitud.getCandidato();
        if (candidato.getCorreo() == null || candidato.getCorreo().isBlank()) return;

        FichaPdfService.FichaPdfGenerada pdfCompleto = null;
        try {
            pdfCompleto = fichaPdfService.generarYGuardarFichaPdf(candidato.getId());
        } catch (Exception ex) {
            log.warn("[MAIL] No se pudo generar Ficha PDF completa para candidato {}: {}", candidato.getId(), ex.getMessage());
        }

        String cargo = solicitud.getCargo() != null ? solicitud.getCargo() : candidato.getCargoPostula();
        String asunto = "Tu solicitud ya fue procesada - Ficha Integral AquaChile";
        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px; border: 1px solid #e0e8ee; border-radius: 12px;">
                  <h2 style="color: #102c42; margin-top: 0;">Proceso de evaluación finalizado</h2>
                  <p style="color: #486277;">Hola <strong>%s</strong>,</p>
                  <p style="color: #486277;">Te informamos que tu solicitud (#%d) para el cargo de <strong>%s</strong> ya fue <strong>procesada</strong> por nuestro equipo evaluador.</p>
                  <p style="color: #486277;">Adjuntamos tu <strong>Ficha de Candidato completa en PDF</strong>, la cual incluye el análisis documental asistido por IA y los antecedentes registrados por el evaluador.</p>
                  <p style="color: #8294a4; font-size: 12px; margin-top: 24px;">Gracias por participar.<br/>AquaChile · Gestión Psicolaboral</p>
                </div>
                """.formatted(
                escaparHtml(candidato.getNombre()),
                solicitud.getId(),
                escaparHtml(cargo != null ? cargo : "Cargo postulado")
        );

        enviarCorreoConAdjuntoOpcional(candidato.getCorreo(), asunto, html, pdfCompleto);
    }

    private void enviarCorreoConAdjuntoOpcional(
            String destinatario,
            String asunto,
            String html,
            FichaPdfService.FichaPdfGenerada adjuntoPdf) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, adjuntoPdf != null, StandardCharsets.UTF_8.name());

            helper.setFrom(remitente, "AquaChile · Gestión Psicolaboral");
            helper.setTo(destinatario.trim());
            helper.setSubject(asunto);
            helper.setText(html, true);

            if (adjuntoPdf != null && adjuntoPdf.contenido() != null) {
                helper.addAttachment(
                        adjuntoPdf.nombreArchivo(),
                        new ByteArrayResource(adjuntoPdf.contenido()),
                        "application/pdf"
                );
            }

            mailSender.send(mensaje);
            log.info("[MAIL] Correo enviado a {} | Asunto: {}", destinatario, asunto);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("[MAIL] Error al enviar correo a {}: {}", destinatario, e.getMessage(), e);
        }
    }

    private static String escaparHtml(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&")
                .replace("<", "<")
                .replace(">", ">");
    }
}