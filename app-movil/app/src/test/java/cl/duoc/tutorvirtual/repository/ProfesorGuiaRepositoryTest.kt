package cl.duoc.tutorvirtual.repository

import cl.duoc.tutorvirtual.data.local.SesionStore
import cl.duoc.tutorvirtual.data.model.Resultado
import cl.duoc.tutorvirtual.data.remote.ApiService
import cl.duoc.tutorvirtual.data.remote.AsignacionRequest
import cl.duoc.tutorvirtual.data.remote.AsignacionResponse
import cl.duoc.tutorvirtual.data.remote.PerfilProfesorRequest
import cl.duoc.tutorvirtual.data.remote.ProfesorResponse
import cl.duoc.tutorvirtual.data.repository.ProfesorGuiaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class ProfesorGuiaRepositoryTest {

    private val api = mockk<ApiService>()
    private val sesion = mockk<SesionStore>()
    private val repo = ProfesorGuiaRepository(api, sesion)

    private val asignacion = AsignacionResponse(1, 2, "Felipe Rojas", "Legislación")
    private val profesor = ProfesorResponse(2, "Felipe Rojas", "Legislación", "Investigación policial", "Seguridad comunitaria", 3)

    private fun errorHttp(codigo: Int): HttpException {
        val error = mockk<HttpException>()
        every { error.code() } returns codigo
        return error
    }

    private fun conToken() {
        every { sesion.token } returns flowOf("abc")
    }

    private fun sinToken() {
        every { sesion.token } returns flowOf(null)
    }

    @Test
    fun obtenerTemasDevuelveLista() = runBlocking {
        coEvery { api.obtenerTemas() } returns listOf("Legislación")
        assertEquals(Resultado.Exito(listOf("Legislación")), repo.obtenerTemas())
    }

    @Test
    fun obtenerTemasSinConexion() = runBlocking {
        coEvery { api.obtenerTemas() } throws IOException()
        assertEquals(Resultado.Error("No se pudo conectar con el servidor"), repo.obtenerTemas())
    }

    @Test
    fun buscarCoincidenciasDevuelveLista() = runBlocking {
        coEvery { api.buscarCoincidencias("Legislación") } returns emptyList()
        assertEquals(Resultado.Exito(emptyList<Any>()), repo.buscarCoincidencias("Legislación"))
    }

    @Test
    fun aceptarProfesorSinTokenPideIniciarSesion() = runBlocking {
        sinToken()
        assertEquals(Resultado.Error(ProfesorGuiaRepository.SIN_TOKEN), repo.aceptarProfesor(2, "Legislación"))
    }

    @Test
    fun aceptarProfesorEnviaElToken() = runBlocking {
        conToken()
        coEvery { api.aceptarProfesor("Bearer abc", AsignacionRequest(2, "Legislación")) } returns asignacion
        assertEquals(Resultado.Exito(asignacion), repo.aceptarProfesor(2, "Legislación"))
        coVerify { api.aceptarProfesor("Bearer abc", any()) }
    }

    @Test
    fun aceptarProfesorRepetidoDaConflicto() = runBlocking {
        conToken()
        coEvery { api.aceptarProfesor(any(), any()) } throws errorHttp(409)
        assertEquals(Resultado.Error("Ya tienes profesor guia o el profesor no tiene cupos"), repo.aceptarProfesor(2, "Legislación"))
    }

    @Test
    fun obtenerMiProfesorSinToken() = runBlocking {
        sinToken()
        assertEquals(Resultado.Error(ProfesorGuiaRepository.SIN_TOKEN), repo.obtenerMiProfesor())
    }

    @Test
    fun obtenerMiProfesorSinAsignar() = runBlocking {
        conToken()
        coEvery { api.obtenerMiProfesor(any()) } throws errorHttp(404)
        assertEquals(Resultado.Error("Todavia no tienes profesor guia asignado"), repo.obtenerMiProfesor())
    }

    @Test
    fun obtenerMiProfesorAsignado() = runBlocking {
        conToken()
        coEvery { api.obtenerMiProfesor("Bearer abc") } returns asignacion
        assertEquals(Resultado.Exito(asignacion), repo.obtenerMiProfesor())
    }

    @Test
    fun guardarPerfilSinToken() = runBlocking {
        sinToken()
        assertEquals(Resultado.Error(ProfesorGuiaRepository.SIN_TOKEN), repo.guardarPerfil("a", "b", "c", 3))
    }

    @Test
    fun guardarPerfilCorrecto() = runBlocking {
        conToken()
        val datos = PerfilProfesorRequest("Legislación", "Investigación policial", "Seguridad comunitaria", 3)
        coEvery { api.guardarPerfil("Bearer abc", datos) } returns profesor
        assertEquals(
            Resultado.Exito(profesor),
            repo.guardarPerfil("Legislación", "Investigación policial", "Seguridad comunitaria", 3)
        )
    }

    @Test
    fun mensajesDeErrorSegunCodigo() = runBlocking {
        conToken()
        val esperados = mapOf(
            400 to "Revisa los datos ingresados",
            401 to "Tu sesion vencio, vuelve a iniciar sesion",
            403 to "No tienes permiso para usar esta opcion",
            500 to "Error del servidor, codigo 500"
        )
        esperados.forEach { (codigo, mensaje) ->
            coEvery { api.guardarPerfil(any(), any()) } throws errorHttp(codigo)
            assertEquals(Resultado.Error(mensaje), repo.guardarPerfil("a", "b", "c", 1))
        }
    }
}
