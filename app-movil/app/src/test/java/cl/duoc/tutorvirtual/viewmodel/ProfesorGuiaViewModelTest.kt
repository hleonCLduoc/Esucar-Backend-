package cl.duoc.tutorvirtual.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfesorGuiaViewModelTest {

    @Test
    fun perfilIncompleto() {
        assertEquals("Elige las tres especialidades", ProfesorGuiaViewModel.validarPerfil("A", null, "C", "3"))
    }

    @Test
    fun especialidadesRepetidas() {
        assertEquals("Las especialidades deben ser distintas", ProfesorGuiaViewModel.validarPerfil("A", "A", "C", "3"))
        assertEquals("Las especialidades deben ser distintas", ProfesorGuiaViewModel.validarPerfil("A", "B", "B", "3"))
    }

    @Test
    fun cuposVacios() {
        assertEquals("Ingresa la cantidad de cupos", ProfesorGuiaViewModel.validarPerfil("A", "B", "C", ""))
    }

    @Test
    fun demasiadosCupos() {
        assertEquals("El maximo es 20 cupos", ProfesorGuiaViewModel.validarPerfil("A", "B", "C", "25"))
    }

    @Test
    fun perfilValido() {
        assertNull(ProfesorGuiaViewModel.validarPerfil("A", "B", "C", "5"))
    }
}
