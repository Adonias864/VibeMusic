package br.com.vibemusic;
import java.util.Locale;
import java.io.File;
public final class AudioFilter {
 private AudioFilter(){}
 public static boolean isWhatsApp(String path,String file){
  if(path!=null){
   String[] parts=path.replace('\\','/').toLowerCase(Locale.ROOT).split("/");
   for(String part:parts){
    if(part.equals("com.whatsapp")||part.equals("com.whatsapp.w4b")||part.equals("whatsapp")||part.equals("whatsapp business")||part.equals("whatsapp audio")||part.equals("whatsapp voice notes")||part.equals("whatsapp business audio")||part.equals("whatsapp business voice notes")) return true;
   }
  }
  // MediaStore sometimes doesn't expose a path; recognize standard WhatsApp recording names.
  if(file!=null && file.toLowerCase(Locale.ROOT).matches("(ptt|aud)-[0-9]{8}-wa[0-9]+(?:\\.[^/]+)?")) return true;
  return false;
 }
 public static String folder(String path,boolean relative){
  if(path==null||path.trim().isEmpty())return "";
  File dir=relative?new File(path):new File(path).getParentFile();
  return dir==null?"":dir.getName();
 }
}
