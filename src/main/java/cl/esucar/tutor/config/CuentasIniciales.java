package cl.esucar.tutor.config;
import cl.esucar.tutor.model.*;
import cl.esucar.tutor.repository.*;
import cl.esucar.tutor.service.ProfesorService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @ConditionalOnProperty(name="app.cuentas-iniciales",havingValue="true")
public class CuentasIniciales implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final PerfilProfesorRepository perfiles;
    private final ProfesorService temas;
    private final BCryptPasswordEncoder encoder;
    private final String password;
    public CuentasIniciales(UsuarioRepository u,PerfilProfesorRepository p,ProfesorService t,
        BCryptPasswordEncoder e,@Value("${ESUCAR_INITIAL_PASSWORD:esucar2026}") String clave) {
        usuarios=u;perfiles=p;temas=t;encoder=e;password=clave;
    }
    private Usuario cuenta(String nombre,String correo,Rol rol) {
        var anterior=usuarios.findByCorreo(correo);
        if(anterior.isPresent()) {
            if(anterior.get().getRol()!=rol) throw new IllegalStateException("Una cuenta inicial ya existe con otro rol; revisar antes de continuar");
            return anterior.get();
        }
        return usuarios.saveAndFlush(new Usuario(nombre,correo,encoder.encode(password),rol));
    }
    @Override @Transactional public void run(ApplicationArguments args) {
        if(password.length()<8 || password.length()>64 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new IllegalStateException("Para crear cuentas iniciales configure ESUCAR_INITIAL_PASSWORD con 8 a 64 caracteres y hasta 72 bytes UTF-8");
        String[] nombres={"Carolina Muñoz","Felipe Rojas","Daniela Fuentes","Rodrigo Araya","Francisca Soto","Mauricio Vargas","Paula Sepúlveda","Esteban Navarro"};
        String[] correos={"carolina.munoz","felipe.rojas","daniela.fuentes","rodrigo.araya","francisca.soto","mauricio.vargas","paula.sepulveda","esteban.navarro"};
        int[] principales={0,0,1,1,2,2,3,3};
        int[] secundarias={1,3,2,0,3,1,0,2};
        int[] terceras={2,1,3,2,0,0,1,1};
        var lista=temas.obtenerTemas();
        for(int i=0;i<nombres.length;i++) {
            var u=cuenta(nombres[i],correos[i]+"@profesor.esucar.cl",Rol.PROFESOR);
            if(!perfiles.existsById(u.getId())) perfiles.save(new PerfilProfesor(u,lista.get(principales[i]),lista.get(secundarias[i]),lista.get(terceras[i]),10));
        }
        cuenta("Lucía Paredes","lucia.paredes@profesor.esucar.cl",Rol.AYUDANTE);
        cuenta("Marcela Valdés","marcela.valdes@profesor.esucar.cl",Rol.COORDINADOR);
    }
}
