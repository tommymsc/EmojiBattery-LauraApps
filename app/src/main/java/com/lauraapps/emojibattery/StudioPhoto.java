package com.lauraapps.emojibattery;
import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import java.io.*;

final class StudioPhoto {
    private static String last="";
    private static Bitmap cached;
    private static File directory(Context c){return new File(c.getNoBackupFilesDir(),"backgrounds");}
    static File file(Context c,String name){
        return name!=null&&name.matches("photo-?[0-9]+[.]jpg")?new File(directory(c),name):null;
    }
    static synchronized void release(){last="";cached=null;}
    static synchronized Bitmap load(Context c,String name){
        if(last.equals(name))return cached;
        File f=file(c,name);
        if(f==null||!f.isFile())return null;
        Bitmap image=BitmapFactory.decodeFile(f.getAbsolutePath());
        if(image!=null){last=name;cached=image;}
        return image;
    }
    static synchronized void forget(Context c,String name){
        File f=file(c,name);
        if(f!=null&&f.exists()&&!f.delete())android.util.Log.w("Studio","Background cleanup deferred");
        if(last.equals(name)){last="";cached=null;}
    }
    static void clean(Context c,String keep){
        File[] saved=directory(c).listFiles();
        if(saved==null)return;
        for(File f:saved)if(!f.getName().equals(keep))forget(c,f.getName());
    }
    static String from(Context c,Uri uri) throws IOException {
        if(!"content".equals(uri.getScheme()))throw new IOException("Invalid source");
        File input=File.createTempFile("source",".tmp",c.getCacheDir());
        try {
            try(InputStream in=c.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(input)){
                if(in==null)throw new IOException("Missing source");
                byte[] buffer=new byte[32768];int n,total=0;
                while((n=in.read(buffer))!=-1){
                    total+=n;if(total>48*1024*1024)throw new IOException("Oversize image");
                    out.write(buffer,0,n);
                }
            }
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
            BitmapFactory.decodeFile(input.getPath(),o);
            if(o.outWidth<1||o.outHeight<1)throw new IOException("Invalid image");
            o.inJustDecodeBounds=false;o.inSampleSize=1;
            while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>2560)o.inSampleSize*=2;
            Bitmap raw=BitmapFactory.decodeFile(input.getPath(),o);
            if(raw==null)throw new IOException("Cannot read image");
            int rotation=1;
            try{rotation=new ExifInterface(input.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);}
            catch(IOException ignored){/* Image without EXIF. */}
            Matrix m=new Matrix();
            float scale=Math.min(1f,1920f/Math.max(raw.getWidth(),raw.getHeight()));
            m.setScale(scale,scale);
            switch(rotation){
                case 2:m.postScale(-1,1);break;
                case 3:m.postRotate(180);break;
                case 4:m.postScale(1,-1);break;
                case 5:m.postRotate(90);m.postScale(-1,1);break;
                case 6:m.postRotate(90);break;
                case 7:m.postRotate(90);m.postScale(1,-1);break;
                case 8:m.postRotate(-90);break;
                default:break;
            }
            Bitmap source=Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),m,true);
            if(source!=raw)raw.recycle();
            File dir=directory(c);
            if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Storage");
            File dest=File.createTempFile("photo",".jpg",dir);
            boolean saved=false;
            try{
                try(FileOutputStream out=new FileOutputStream(dest)){
                    if(!source.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException("Encoding");
                }
                saved=true;return dest.getName();
            }finally{source.recycle();if(!saved)forget(c,dest.getName());}
        }finally{if(!input.delete())input.deleteOnExit();}
    }
}