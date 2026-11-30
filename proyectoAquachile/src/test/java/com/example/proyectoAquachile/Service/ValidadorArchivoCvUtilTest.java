package com.example.proyectoAquachile.Service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ValidadorArchivoCvUtilTest {

    @Test
    void validar_pdfValido_retornaMetadatosYSha256() {
        byte[] pdfBytes = "%PDF-1.7\nContenido prueba".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("archivo", "C:\\temp\\CV_Juan.pdf", "application/pdf", pdfBytes);

        ValidadorArchivoCvUtil.ArchivoCvValidado res = ValidadorArchivoCvUtil.validar(file);

        assertEquals("CV_Juan.pdf", res.nombreSeguro());
        assertEquals("application/pdf", res.tipoMimeDetectado());
        assertEquals(pdfBytes.length, res.tamanoBytes());
        assertEquals(64, res.hashSha256().length());
    }

    @Test
    void validar_docxValido_retornaMimeDocx() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zos.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile file = new MockMultipartFile("archivo", "cv.docx", "application/octet-stream", baos.toByteArray());

        ValidadorArchivoCvUtil.ArchivoCvValidado res = ValidadorArchivoCvUtil.validar(file);
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", res.tipoMimeDetectado());
    }

    @Test
    void validar_docValido_retornaMimeMsWord() {
        byte[] docMagic = new byte[]{(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0, (byte) 0xa1, (byte) 0xb1, 0x1a, (byte) 0xe1, 0x00};
        MockMultipartFile file = new MockMultipartFile("archivo", "cv.doc", "application/msword", docMagic);

        ValidadorArchivoCvUtil.ArchivoCvValidado res = ValidadorArchivoCvUtil.validar(file);
        assertEquals("application/msword", res.tipoMimeDetectado());
    }

    @Test
    void validar_casosInvalidos_lanzanBadRequest() {
        MockMultipartFile vacio = new MockMultipartFile("archivo", "cv.pdf", "application/pdf", new byte[0]);
        assertThrows(ResponseStatusException.class, () -> ValidadorArchivoCvUtil.validar(vacio));

        MockMultipartFile exe = new MockMultipartFile("archivo", "virus.exe", "application/octet-stream", new byte[]{1, 2, 3});
        assertThrows(ResponseStatusException.class, () -> ValidadorArchivoCvUtil.validar(exe));

        MockMultipartFile firmaFalsa = new MockMultipartFile("archivo", "falso.pdf", "application/pdf", "NO_ES_PDF".getBytes());
        assertThrows(ResponseStatusException.class, () -> ValidadorArchivoCvUtil.validar(firmaFalsa));

        assertEquals("malicioso.pdf", ValidadorArchivoCvUtil.sanitizarNombreArchivo("../malicioso.pdf"));
        assertThrows(ResponseStatusException.class, () -> ValidadorArchivoCvUtil.sanitizarNombreArchivo("   "));
        assertThrows(ResponseStatusException.class, () -> ValidadorArchivoCvUtil.sanitizarNombreArchivo(null));
    }
}