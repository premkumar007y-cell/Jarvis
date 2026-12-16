package com.heartbeat.jarvis;
import java.net.*;import java.io.*;import java.nio.charset.StandardCharsets;import org.json.*;
public class AiClient {
 public static volatile String endpoint="", model="", token="";
 public static boolean configured(){return !endpoint.isEmpty()&&!model.isEmpty();}
 public static String ask(String question)throws Exception {
 URL url=new URL(endpoint);if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null)throw new IOException("Use a trusted HTTPS endpoint");
 HttpURLConnection c=(HttpURLConnection)url.openConnection();try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(30000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");if(!token.isEmpty())c.setRequestProperty("Authorization","Bearer "+token);
 JSONArray messages=new JSONArray();messages.put(new JSONObject().put("role","system").put("content","You are Jarvis, a friendly age-appropriate assistant. Reply concisely in the user's language, Tamil or English. Never claim to control the phone."));messages.put(new JSONObject().put("role","user").put("content",question));
 byte[] data=new JSONObject().put("model",model).put("messages",messages).put("max_tokens",500).toString().getBytes(StandardCharsets.UTF_8);try(OutputStream out=c.getOutputStream()){out.write(data);}int status=c.getResponseCode();if(status<200||status>=300)throw new IOException("AI server returned HTTP "+status);
 ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>1000000)throw new IOException("Response too large");}}return new JSONObject(out.toString("UTF-8")).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
 }finally{c.disconnect();}
 }
}