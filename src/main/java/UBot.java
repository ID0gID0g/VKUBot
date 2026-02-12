import api.Commands;
import api.CommandsInteracting;
import com.vk.api.sdk.client.VkApiClient;
import com.vk.api.sdk.client.actors.UserActor;
import com.vk.api.sdk.exceptions.ApiException;
import com.vk.api.sdk.exceptions.ClientException;
import com.vk.api.sdk.httpclient.HttpTransportClient;

public class UBot {
    private final UserActor user;
    private final VkApiClient api;

    public UBot(String token, Integer id){
        this.user = new UserActor(id, token);
        this.api = new VkApiClient(new HttpTransportClient());
    }

    private void initModuleOne() throws InterruptedException {
        Commands commands1 = new Commands(user, api);
        try {
            while (true){
                commands1.setCommands();
                Thread.sleep(3000);
            }
        } catch (ClientException | ApiException ignored) {}
    }

    public void start(){
        try {
            initModuleOne();
        } catch (InterruptedException ignored) {}
    }
}
