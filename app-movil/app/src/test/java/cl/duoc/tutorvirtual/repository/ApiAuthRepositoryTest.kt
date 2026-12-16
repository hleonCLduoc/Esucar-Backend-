package cl.duoc.tutorvirtual.repository

import cl.duoc.tutorvirtual.data.local.SesionStore
import cl.duoc.tutorvirtual.data.local.dao.UsuarioDao
import cl.duoc.tutorvirtual.data.model.DatosRegistro
import cl.duoc.tutorvirtual.data.model.Resultado
import cl.duoc.tutorvirtual.data.model.Rol
import cl.duoc.tutorvirtual.data.model.Usuario
import cl.duoc.tutorvirtual.data.remote.ApiService
import cl.duoc.tutorvirtual.data.remote.LoginResponse
import cl.duoc.tutorvirtual.data.remote.RetrofitClient
import cl.duoc.tutorvirtual.data.remote.UsuarioResponse
import cl.duoc.tutorvirtual.data.repository.ApiAuthRepository
import cl.duoc.tutorvirtual.data.repository.RoomAuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class ApiAuthRepositoryTest {

    private val api = mockk<ApiService>()
    private val dao = mockk<UsuarioDao>(relaxed = true)
    private val sesion = mockk<SesionStore>(relaxed = true)
    private val local = mockk<RoomAuthRepository>(relaxed = true)
    private lateinit var repo: ApiAuthRepository

    private val alumno = UsuarioResponse(7, "Ana Farmer", "ana@alumno.esucar.cl", "ESTUDIANTE")
    private val profesor = UsuarioResponse(8, "Felipe Rojas", "felipe@profesor.esucar.cl", "PROFESOR")

    private fun errorHttp(codigo: Int): HttpException {
        val error = mockk<HttpException>()
        every { error.code() } returns codigo
        return error
    }

    @Before
    fun preparar() {
        mockkObject(RetrofitClient)
        every { RetrofitClient.api } returns api
        coEvery { dao.buscarPorCorreo(any()) } returns null
        repo = ApiAuthRepository(dao, sesion, local)
    }

    @After
    fun limpiar() {
        unmockkObject(RetrofitClient)
    }

    @Test
    fun estudianteConCorreoIncorrecto() = runBlocking {
        val datos = DatosRegistro("Ana", "ana@gmail.com", Rol.ESTUDIANTE, "Cabo", "Clave1234")
        assertEquals(Resultado.Error("Los estudiantes deben usar un correo @alumno.esucar.cl"), repo.registrar(datos))
    }

    @Test
    fun docenteConCorreoIncorrecto() = runBlocking {
        val datos = DatosRegistro("Felipe", "felipe@alumno.esucar.cl", Rol.DOCENTE, null, "Clave1234")
        assertEquals(Resultado.Error("Los docentes deben usar un correo @profesor.esucar.cl"), repo.registrar(datos))
    }

    @Test
    fun registroCorrectoGuardaTokenYCopiaLocal() = runBlocking {
        coEvery { api.registrar(any()) } returns alumno
        coEvery { api.login(any()) } returns LoginResponse("abc", alumno)
        val datos = DatosRegistro("Ana Farmer", "ana@alumno.esucar.cl", Rol.ESTUDIANTE, "Cabo", "Clave1234")
        val resultado = repo.registrar(datos)
        assertEquals(Resultado.Exito(Usuario("7", "Ana Farmer", "ana@alumno.esucar.cl", Rol.ESTUDIANTE, "Cabo")), resultado)
        coVerify { sesion.guardarToken("abc") }
        coVerify { dao.guardar(any()) }
        coVerify { sesion.guardar("7") }
    }

    @Test
    fun registroDuplicado() = runBlocking {
        coEvery { api.registrar(any()) } throws errorHttp(409)
        val datos = DatosRegistro("Ana", "ana@alumno.esucar.cl", Rol.ESTUDIANTE, "Cabo", "Clave1234")
        assertEquals(Resultado.Error("Ya existe una cuenta con ese correo"), repo.registrar(datos))
    }

    @Test
    fun registroSinConexion() = runBlocking {
        coEvery { api.registrar(any()) } throws IOException()
        val datos = DatosRegistro("Ana", "ana@alumno.esucar.cl", Rol.ESTUDIANTE, "Cabo", "Clave1234")
        assertEquals(Resultado.Error("No se pudo conectar con el servidor"), repo.registrar(datos))
    }

    @Test
    fun loginDeProfesorQuedaComoDocente() = runBlocking {
        coEvery { api.login(any()) } returns LoginResponse("xyz", profesor)
        val resultado = repo.iniciarSesion("felipe@profesor.esucar.cl", "Clave1234")
        assertEquals(Resultado.Exito(Usuario("8", "Felipe Rojas", "felipe@profesor.esucar.cl", Rol.DOCENTE, null)), resultado)
        coVerify { sesion.guardarToken("xyz") }
    }

    @Test
    fun loginRechazadoUsaLaCopiaLocal() = runBlocking {
        coEvery { api.login(any()) } throws errorHttp(401)
        coEvery { local.iniciarSesion(any(), any()) } returns Resultado.Error("Correo o contraseña incorrectos.")
        repo.iniciarSesion("ana@alumno.esucar.cl", "mala")
        coVerify { local.iniciarSesion("ana@alumno.esucar.cl", "mala") }
    }

    @Test
    fun loginSinConexionUsaLaCopiaLocal() = runBlocking {
        coEvery { api.login(any()) } throws IOException()
        coEvery { local.iniciarSesion(any(), any()) } returns Resultado.Error("Correo o contraseña incorrectos.")
        repo.iniciarSesion("ana@alumno.esucar.cl", "Clave1234")
        coVerify { local.iniciarSesion("ana@alumno.esucar.cl", "Clave1234") }
    }

    @Test
    fun loginConErrorDelServidor() = runBlocking {
        coEvery { api.login(any()) } throws errorHttp(500)
        assertEquals(Resultado.Error("Error del servidor, código 500"), repo.iniciarSesion("a@alumno.esucar.cl", "x"))
    }

    @Test
    fun cerrarSesionUsaElRepositorioLocal() = runBlocking {
        repo.cerrarSesion()
        coVerify { local.cerrarSesion() }
    }
}
