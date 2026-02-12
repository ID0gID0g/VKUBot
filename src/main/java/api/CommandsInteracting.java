package api;

import com.vk.api.sdk.actions.Photos;
import com.vk.api.sdk.client.VkApiClient;
import com.vk.api.sdk.client.actors.UserActor;
import com.vk.api.sdk.exceptions.ApiException;
import com.vk.api.sdk.exceptions.ClientException;
import com.vk.api.sdk.objects.friends.GetOrder;
import com.vk.api.sdk.objects.messages.ConversationWithMessage;
import com.vk.api.sdk.objects.messages.MessageAttachment;
import com.vk.api.sdk.objects.photos.responses.GetMessagesUploadServerResponse;
import com.vk.api.sdk.objects.photos.responses.SaveMessagesPhotoResponse;
import com.vk.api.sdk.objects.users.Fields;
import com.vk.api.sdk.objects.users.responses.GetResponse;
import com.vk.api.sdk.queries.photos.PhotosGetQuery;
import org.apache.commons.io.IOUtils;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CommandsInteracting {
    private final UserActor user;
    private final VkApiClient api;
    private List<ConversationWithMessage> items;

    public CommandsInteracting(UserActor user, VkApiClient api){
        this.user = user;
        this.api = api;
    }

    public void friends(ConversationWithMessage item) throws ClientException, ApiException {
        StringBuilder builder = new StringBuilder();
        int count;
        int general;

        if ((item.getLastMessage().getReplyMessage() != null) && (item.getLastMessage().getReplyMessage().getFromId() > 0)){
                try {
                    count = api.friends().get(user).userId(item.getLastMessage().getReplyMessage().getFromId()).order(GetOrder.HINTS).execute().getCount();
                    builder.append("У @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователя) было обнаружено ").append(count).append(" друзей.\n");
                    general = api.friends().getMutual(user).targetUid(item.getLastMessage().getReplyMessage().getFromId()).execute().size();
                    if (general > 1) builder.append("Общих друзей ").append(general);
                } catch (Exception ignor){
                    builder.append("У @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователя) закрытый профиль.\nДля просмотра друзей @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователя) добавьте его в друзья.");
                }
        } else {
            count = api.friends().get(user).userId(user.getId()).order(GetOrder.HINTS).execute().getCount();
            builder.append("У @id").append(user.getId()).append("(вас) было обнаружено ").append(count).append(" друзей.\n");
        }

        edit(item, builder.toString());
    }

    public void flud(ConversationWithMessage item) throws ClientException, ApiException, InterruptedException {
        if ((item.getLastMessage().getReplyMessage() != null) && (item.getLastMessage().getReplyMessage().getFromId() > 0)){
            for (int i = 1; i <= 21921;i++){
                String url = String.format("https://vk.com/sticker/1-%d-128", i);
                GetMessagesUploadServerResponse a = api.photos().getMessagesUploadServer(user).peerId(item.getConversation().getPeer().getId()).execute();
                String fileName = downloadForURL(url);
                String result = null;
                try {
                    SaveMessagesPhotoResponse res = loadPhoto(createPOST(a.getUploadUrl().toString(), fileName));
                    result = "photo"+res.getOwnerId()+"_"+ res.getId()+"_"+res.getAccessKey();
                } catch (Exception ignored) {}
                api.messages().send(user)
                        .message("стик №"+i)
                        .peerId(item.getConversation().getPeer().getId())
                        .attachment(result)
                        .randomId(new Random().nextInt(10000))
                        .execute();
                Thread.sleep(5000);
            }
        }
    }



    public void friendAdd(ConversationWithMessage item) throws ClientException, ApiException {
        StringBuilder textbuilder = new StringBuilder();
        StringBuilder builder = new StringBuilder();
        String[] text;
        if (item.getLastMessage().getReplyMessage() != null){
            if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 0){
                text = item.getLastMessage().getText().split(" ");
                if (text.length > 0){
                    for (int i = 1; i< text.length; i++){
                        textbuilder.append(text[i]);
                    }
                    api.friends().add(user)
                            .userId(item.getLastMessage().getReplyMessage().getFromId())
                            .follow(false)
                            .text(textbuilder.toString())
                            .execute();
                } else api.friends().add(user)
                        .userId(item.getLastMessage().getReplyMessage().getFromId())
                        .follow(false)
                        .execute();
                builder.append("Заявка в друзья успешно отправлена @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователю)!");
            } else if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 1){
                builder.append("Заявка в друзья уже отправлена @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователю)!");
            } else if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 2){
                api.friends().add(user)
                        .userId(item.getLastMessage().getReplyMessage().getFromId())
                        .follow(false)
                        .execute();
                builder.append("Заявка от @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователя) одобрена!");
            }  else if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 3){
                builder.append("Данный @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователь) уже является вашим другом!");
            }
        } else  builder.append("Для использования данной команды создайте ответ на сообщение пользователя, которого вы хотите добавить в друзья.\n");

        edit(item, builder.toString());
    }

    public void friendDel(ConversationWithMessage item) throws ClientException, ApiException {
        StringBuilder builder = new StringBuilder();
        if (item.getLastMessage().getReplyMessage() != null){
            if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) != 0){
                try {
                    if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 1){
                        api.friends().delete(user).userId(item.getLastMessage().getReplyMessage().getFromId()).execute();
                        builder.append("Подписка на @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователя) была отменена!");
                    } else if (Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 2){
                        api.friends().delete(user).userId(item.getLastMessage().getReplyMessage().getFromId()).execute();
                        builder.append("Заяка в друзья от @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователя) была отклонена!");
                    } else if(Integer.parseInt(api.friends().areFriends(user, item.getLastMessage().getReplyMessage().getFromId()).execute().get(0).getFriendStatus().getValue()) == 3){
                        api.friends().delete(user).userId(item.getLastMessage().getReplyMessage().getFromId()).execute();
                        builder.append("@id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(Пользователь) был удален из вашего списка друзей!");
                    }
                } catch (Exception e){      e.printStackTrace();    }
            } else {
                builder.append("Данный @id").append(item.getLastMessage().getReplyMessage().getFromId()).append("(пользователь) не является вашим другом!");
            }
        } else  builder.append("Для использования данной команды создайте ответ на сообщение пользователя, которого вы хотите добавить в друзья.\n");

        edit(item, builder.toString());
    }

    public void stat(ConversationWithMessage item) throws ClientException, ApiException {
        StringBuilder builder = new StringBuilder();
        StringBuilder builder1 = new StringBuilder("photo");
        GetResponse info;
        if (item.getLastMessage().getReplyMessage() != null){
            info = api.users().get(user).userIds(String.valueOf(item.getLastMessage().getReplyMessage().getFromId())).fields(Fields.FIRST_NAME_NOM, Fields.LAST_NAME_NOM, Fields.STATUS, Fields.PHOTO_400_ORIG, Fields.FOLLOWERS_COUNT, Fields.COMMON_COUNT).execute().get(0);
            builder.append("▬▬▬▬▬▬▬▬▬▬\n\uD83D\uDC64 Имя: @id").append(info.getId()).append("(").append(info.getFirstName()).append(" ").append(info.getLastName()).append(")");
            builder.append("\n\uD83D\uDCAC Статус: ").append(info.getStatus());
            builder.append("\n");
            builder.append("\n\uD83D\uDC65 Друзья: ").append(api.friends().get(user).userId(item.getLastMessage().getReplyMessage().getFromId()).order(GetOrder.HINTS).execute().getCount()).append(" (").append(info.getCommonCount()).append(")");
            if (info.getFollowersCount() != null){
                builder.append("\n\uD83D\uDC40 Подписчиков: ").append(info.getFollowersCount());
            } else builder.append("\n\uD83D\uDC40 Подписчиков: 0");
            builder.append("\n▬▬▬▬▬▬▬▬▬▬");
            GetMessagesUploadServerResponse a = api.photos().getMessagesUploadServer(user).peerId(item.getConversation().getPeer().getId()).execute();

            String fileName = downloadForURL(info.getPhoto400Orig().toString());
            try {
                SaveMessagesPhotoResponse res = loadPhoto(createPOST(a.getUploadUrl().toString(), fileName));
                builder1.append(res.getOwnerId()).append("_").append(res.getId()).append("_").append(res.getAccessKey());
                System.out.println(builder1);
            } catch (Exception ignored) {}
        }
        System.out.println(builder1.toString());
        edit(item, builder.toString(), builder1.toString());
    }

    private void edit(ConversationWithMessage item, String after) throws ClientException, ApiException {
        if (Objects.equals(item.getLastMessage().getFromId(), user.getId())){
            api.messages().edit(user, item.getConversation().getPeer().getId()).messageId(item.getLastMessage().getId()).message(after).execute();
        }
    }
    private void edit(ConversationWithMessage item, String after, String attachment) throws ClientException, ApiException {
        if (Objects.equals(item.getLastMessage().getFromId(), user.getId())){
            api.messages().edit(user, item.getConversation().getPeer().getId()).messageId(item.getLastMessage().getId()).message(after).attachment(attachment).execute();
        }
    }

    private String downloadForURL(String ulr) {
        String fileName = "src/main/resources/avatar.png";
        try{
            URL url = new URL(ulr);
            InputStream inputStream = url.openStream();
            OutputStream outputStream = new FileOutputStream(fileName);
            byte[] buffer = new byte[2048];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
            inputStream.close();
            outputStream.close();

        } catch(Exception ignored) {}
        return fileName;
    }
    private String createPOST(String uri, String filename) throws IOException {
        CloseableHttpClient httpClient = HttpClients.createDefault();
        HttpPost uploadFile = new HttpPost(uri);
        MultipartEntityBuilder builder = MultipartEntityBuilder.create();
        builder.addTextBody("file", "file", ContentType.TEXT_PLAIN);

        File f = new File(filename);
        builder.addBinaryBody(
                "file",
                new FileInputStream(f),
                ContentType.APPLICATION_OCTET_STREAM,
                f.getName()
        );

        HttpEntity multipart = builder.build();
        uploadFile.setEntity(multipart);
        CloseableHttpResponse response = httpClient.execute(uploadFile);
        HttpEntity responseEntity = response.getEntity();
        String str =  IOUtils.toString(responseEntity.getContent(), StandardCharsets.UTF_8);
        str = str.replaceAll("\\\\", "");
        return str;
    }

    private SaveMessagesPhotoResponse loadPhoto(String response) throws Exception {
        String serverRel = "\"server\":([\\d]+)";
        String hashRel = "\"hash\":\"([\\w]+)\"";
        String photosRel = "photo\":\"(.+?)\",\"hash";
        Pattern pattern = Pattern.compile(serverRel);
        Matcher matcher = pattern.matcher(response);
        matcher.find();
        int server = Integer.parseInt(matcher.group(1));
        pattern = Pattern.compile(hashRel);
        matcher = pattern.matcher(response);
        matcher.find();
        String hash = matcher.group(1);
        pattern = Pattern.compile(photosRel);
        matcher = pattern.matcher(response);
        matcher.find();
        String photo = matcher.group(1);

        return api.photos().saveMessagesPhoto(user, photo).server(server).hash(hash).execute().get(0);
    }

}
