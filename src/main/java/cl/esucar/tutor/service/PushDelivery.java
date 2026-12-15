package cl.esucar.tutor.service;
import cl.esucar.tutor.repository.DispositivoPushRepository;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.*;
import com.google.firebase.messaging.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.scheduling.annotation.Async;
import org.slf4j.LoggerFactory;
import java.io.ByteArrayInputStream;
import java.util.Base64;

@Service
public class PushDelivery {
    private final DispositivoPushRepository dispositivos;
    private final String credencial;
    private volatile FirebaseApp app;
    public PushDelivery(DispositivoPushRepository d,@Value("${FIREBASE_CREDENTIALS_BASE64:}") String c) {dispositivos=d;credencial=c;}
    public boolean configurado() {return !credencial.isBlank();}
    private synchronized FirebaseApp firebase() throws java.io.IOException {
        if(app==null) {
            var bytes=Base64.getDecoder().decode(credencial);
            var options=FirebaseOptions.builder().setCredentials(GoogleCredentials.fromStream(new ByteArrayInputStream(bytes)))
                .setConnectTimeout(5000).setReadTimeout(5000).build();
            app=FirebaseApp.initializeApp(options,"esucar-push");
        }
        return app;
    }
    @Async("pushExecutor") @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
    public void enviar(AcademicoService.EventoAviso e) {
        if(!configurado()) return; // El aviso siempre queda en la bandeja, aunque Firebase no esté configurado.
        for(var d:dispositivos.findByUsuarioId(e.usuarioId())) {
            try {
                FirebaseMessaging.getInstance(firebase()).send(Message.builder().setToken(d.token)
                    .setNotification(Notification.builder().setTitle(e.titulo()).setBody(e.texto()).build())
                    .putData("usuarioId",e.usuarioId().toString()).putData("avisoId",e.avisoId().toString())
                    .setAndroidConfig(AndroidConfig.builder().setPriority(AndroidConfig.Priority.HIGH)
                        .setNotification(AndroidNotification.builder().setChannelId("academico").setTag("aviso-"+e.avisoId()).build()).build()).build());
            } catch(FirebaseMessagingException ex) {
                if(ex.getMessagingErrorCode()==MessagingErrorCode.UNREGISTERED) dispositivos.deleteById(d.token);
                LoggerFactory.getLogger(PushDelivery.class).warn("No se pudo entregar un aviso push; permanece en la bandeja del usuario");
            } catch(Exception ex) {
                LoggerFactory.getLogger(PushDelivery.class).warn("Revisar la configuración de Firebase: no se pudo entregar un aviso push");
            }
        }
    }
}
