package br.com.vibemusic;
public class AudioFilterTest{
 static void ex(boolean expected,String path,String filename){if(AudioFilter.isWhatsApp(path,filename)!=expected)throw new AssertionError(path+" / "+filename);}
 public static void main(String[] args){
  ex(true,"Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio/","audio.mp3");
  ex(true,"/storage/emulated/0/WhatsApp/Media/WhatsApp Voice Notes/202612/","audio.opus");
  ex(true,"Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Audio/","audio.m4a");
  ex(true,"/storage/ABCD/WhatsApp Audio/","som.ogg");
  ex(true,"ANDROID/MEDIA/COM.WHATSAPP/Media/","a.mp3");
  ex(true,null,"PTT-20261223-WA0001.opus");
  ex(true,null,"AUD-20261223-WA0012.mp3");
  ex(false,"Music/","Hino 399.mp3");
  ex(false,"Download/","Música.mp3");
  ex(false,"Music/WhatsApp Hits/","Cancao.flac");
  ex(false,null,"rock.mp3");
  if(!AudioFilter.folder("Music/Artista/",true).equals("Artista")||!AudioFilter.folder("/storage/emulated/0/Music/Artista/faixa.mp3",false).equals("Artista"))throw new AssertionError("pastas");
  System.out.println("12 casos de biblioteca validados");
 }
}
