package api;

import com.vk.api.sdk.client.VkApiClient;
import com.vk.api.sdk.client.actors.UserActor;
import com.vk.api.sdk.exceptions.ApiException;
import com.vk.api.sdk.exceptions.ClientException;
import com.vk.api.sdk.objects.messages.ConversationWithMessage;

import java.util.List;
import java.util.Objects;

public class Commands {
    private final CommandsInteracting commands;
    private final UserActor user;
    private final VkApiClient api;
    private List<ConversationWithMessage> items;

    public  Commands(UserActor user, VkApiClient api){
        this.user = user;
        this.api = api;
        this.commands = new CommandsInteracting(user, api);
        update();
    }

    public void setCommands() throws ClientException, ApiException, InterruptedException {
        for (ConversationWithMessage item : items) {
            System.out.println(item);
            if (item.getLastMessage().getText().equalsIgnoreCase(".друзья") && (Objects.equals(item.getLastMessage().getFromId(), user.getId()))) commands.friends(item);
            if (item.getLastMessage().getText().startsWith(".друзья+") && (Objects.equals(item.getLastMessage().getFromId(), user.getId()))) commands.friendAdd(item);
            if (item.getLastMessage().getText().equalsIgnoreCase(".друзья-") && (Objects.equals(item.getLastMessage().getFromId(), user.getId()))) commands.friendDel(item);
            if (item.getLastMessage().getText().equalsIgnoreCase(".стат") && (Objects.equals(item.getLastMessage().getFromId(), user.getId()))) commands.stat(item);
            if (item.getLastMessage().getText().equalsIgnoreCase(".флуд") && (Objects.equals(item.getLastMessage().getFromId(), user.getId()))) commands.flud(item);

        }
        update();
    }

    private void update(){
        try {
            this.items = api.messages().getConversations(user).count(10).execute().getItems();
        } catch (ClientException | ApiException ignored) {}
    }
}
