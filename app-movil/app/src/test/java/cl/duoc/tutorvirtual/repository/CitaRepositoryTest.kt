package cl.duoc.tutorvirtual.repository

import cl.duoc.tutorvirtual.data.local.dao.CitaDao
import cl.duoc.tutorvirtual.data.model.Resultado
import cl.duoc.tutorvirtual.data.remote.CrossrefAutor
import cl.duoc.tutorvirtual.data.remote.CrossrefFecha
import cl.duoc.tutorvirtual.data.remote.CrossrefRespuesta
import cl.duoc.tutorvirtual.data.remote.CrossrefService
import cl.duoc.tutorvirtual.data.remote.CrossrefTrabajo
import cl.duoc.tutorvirtual.data.repository.CitaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class CitaRepositoryTest {

    private val crossref = mockk<CrossrefService>()
    private val dao = mockk<CitaDao>(relaxed = true)
    private val repo = CitaRepository(crossref, dao)

    private fun errorHttp(codigo: Int): HttpException {
        val error = mockk<HttpException>()
        every { error.code() } returns codigo
        return error
    }

    private val articulo = CrossrefTrabajo(
        title = listOf("Titulo del articulo"),
        author = listOf(CrossrefAutor("Juan Pablo", "Perez"), CrossrefAutor("Maria", "Soto")),
        issued = CrossrefFecha(listOf(listOf(2020, 5))),
        revista = listOf("Revista Policial"),
        volume = "12",
        issue = "3",
        page = "10-20",
        doi = "10.1234/abc"
    )

    @Test
    fun limpiarDoiQuitaElPrefijo() {
        assertEquals("10.1234/abc", CitaRepository.limpiarDoi(" https://doi.org/10.1234/abc "))
        assertEquals("10.1234/abc", CitaRepository.limpiarDoi("doi:10.1234/abc"))
    }

    @Test
    fun formatearAutorUsaApellidoEIniciales() {
        assertEquals("Perez, J. P.", CitaRepository.formatearAutor(CrossrefAutor("Juan Pablo", "Perez")))
        assertEquals("Perez", CitaRepository.formatearAutor(CrossrefAutor(null, "Perez")))
    }

    @Test
    fun formatearAutoresSegunCantidad() {
        assertEquals("", CitaRepository.formatearAutores(emptyList()))
        assertEquals("Soto, M.", CitaRepository.formatearAutores(listOf(CrossrefAutor("Maria", "Soto"))))
        assertEquals(
            "Perez, J., Soto, M., & Rojas, A.",
            CitaRepository.formatearAutores(
                listOf(CrossrefAutor("Juan", "Perez"), CrossrefAutor("Maria", "Soto"), CrossrefAutor("Ana", "Rojas"))
            )
        )
    }

    @Test
    fun formatearApaCompleto() {
        val cita = CitaRepository.formatearApa(articulo)
        assertEquals(
            "Perez, J. P., & Soto, M. (2020). Titulo del articulo. Revista Policial, 12(3), 10-20. https://doi.org/10.1234/abc",
            cita
        )
    }

    @Test
    fun formatearApaSinDatosOpcionales() {
        val vacio = CrossrefTrabajo(null, null, null, null, null, null, null, null)
        assertEquals("(s.f.). Sin titulo.", CitaRepository.formatearApa(vacio))
    }

    @Test
    fun buscarCitaRechazaDoiInvalido() = runBlocking {
        val resultado = repo.buscarCita("abc")
        assertEquals(Resultado.Error("El DOI debe empezar con 10."), resultado)
    }

    @Test
    fun buscarCitaDevuelveLaReferencia() = runBlocking {
        coEvery { crossref.buscarPorDoi("10.1234/abc") } returns CrossrefRespuesta(articulo)
        val resultado = repo.buscarCita("10.1234/abc")
        assertTrue(resultado is Resultado.Exito)
    }

    @Test
    fun buscarCitaMuestraErrorSiNoExiste() = runBlocking {
        coEvery { crossref.buscarPorDoi(any()) } throws errorHttp(404)
        assertEquals(Resultado.Error("No se encontro un articulo con ese DOI"), repo.buscarCita("10.9/x"))
    }

    @Test
    fun buscarCitaMuestraErrorDelServicio() = runBlocking {
        coEvery { crossref.buscarPorDoi(any()) } throws errorHttp(500)
        assertEquals(Resultado.Error("Error del servicio de citas, codigo 500"), repo.buscarCita("10.9/x"))
    }

    @Test
    fun buscarCitaSinConexion() = runBlocking {
        coEvery { crossref.buscarPorDoi(any()) } throws IOException()
        assertEquals(Resultado.Error("No se pudo conectar con el servicio de citas"), repo.buscarCita("10.9/x"))
    }

    @Test
    fun guardarYEliminarUsanElDao() = runBlocking {
        repo.guardar("u1", "texto")
        repo.eliminar(5)
        coVerify { dao.insertar(match { it.usuarioId == "u1" && it.texto == "texto" }) }
        coVerify { dao.eliminar(5) }
    }

    @Test
    fun observarCitasLeeDelDao() {
        every { dao.observarDeUsuario("u1") } returns flowOf(emptyList())
        repo.observarCitas("u1")
        verify { dao.observarDeUsuario("u1") }
    }
}
