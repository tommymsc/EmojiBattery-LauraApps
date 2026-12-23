package com.lauraapps.emojibattery;

import android.graphics.*;
import android.media.*;
import android.os.SystemClock;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.function.IntConsumer;

final class ShareMovie {
    static final int W=720,H=1280,FPS=24,FRAMES=8*FPS;
    private final int[] rgb=new int[W*H];
    private final byte[] yRow=new byte[W],uRow=new byte[W/2],vRow=new byte[W/2];

    private static void row(Image.Plane plane, int y,byte[] data){
        ByteBuffer b=plane.getBuffer();
        int start=y*plane.getRowStride(), step=plane.getPixelStride();
        if(step==1){b.position(start);b.put(data);}
        else for(int i=0;i<data.length;i++)b.put(start+i*step,data[i]);
    }
    // Limited-range BT.601. Average each 2x2 cell before chroma subsampling.
    private void convert(Bitmap frame,Image image){
        frame.getPixels(rgb,0,W,0,0,W,H);
        Image.Plane[] planes=image.getPlanes();
        for(int y=0;y<H;y++){
            for(int x=0;x<W;x++){
                int i=y*W+x,p=rgb[i],r=p>>16&255,g=p>>8&255,b=p&255;
                yRow[x]=(byte)(16+((66*r+129*g+25*b+128)>>8));
                if(((x|y)&1)==0){
                    int q=rgb[i+1],s=rgb[i+W],t=rgb[i+W+1];
                    r=(r+(q>>16&255)+(s>>16&255)+(t>>16&255)+2)>>2;
                    g=(g+(q>>8&255)+(s>>8&255)+(t>>8&255)+2)>>2;
                    b=(b+(q&255)+(s&255)+(t&255)+2)>>2;
                    uRow[x/2]=(byte)(128+((-38*r-74*g+112*b+128)>>8));
                    vRow[x/2]=(byte)(128+((112*r-94*g-18*b+128)>>8));
                }
            }
            row(planes[0],y,yRow);
            if((y&1)==0){row(planes[1],y/2,uRow);row(planes[2],y/2,vRow);}
        }
    }
    void write(DesignScene scene,File output,IntConsumer progress)throws IOException,InterruptedException {
        Bitmap frame=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(frame);
        DesignScene.Sequence sequence=scene.new Sequence();
        MediaFormat f=MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,W,H);
        f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        f.setInteger(MediaFormat.KEY_FRAME_RATE,FPS);
        f.setInteger(MediaFormat.KEY_BIT_RATE,5200000);
        f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
        f.setInteger(MediaFormat.KEY_COLOR_STANDARD,MediaFormat.COLOR_STANDARD_BT601_NTSC);
        f.setInteger(MediaFormat.KEY_COLOR_RANGE,MediaFormat.COLOR_RANGE_LIMITED);
        MediaCodec codec=MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        MediaMuxer mux=null;
        try{
            codec.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
            codec.start();
            mux=new MediaMuxer(output.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            int n=0,track=-1,written=0;
            long last=SystemClock.elapsedRealtime();
            while(true){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                if(SystemClock.elapsedRealtime()-last>15000)throw new IOException("Encoder stalled");
                int in=n<=FRAMES?codec.dequeueInputBuffer(5000):-1;
                if(in>=0){
                    boolean end=n==FRAMES;
                    if(!end){
                        sequence.frame(canvas,n*1000L/FPS);
                        Image image=codec.getInputImage(in);
                        if(image==null)throw new IOException("No flexible YUV input");
                        convert(frame,image);
                    }
                    codec.queueInputBuffer(in,0,end?0:W*H*3/2,n*1000000L/FPS,end?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
                    if(!end)progress.accept(100*n/FRAMES);
                    n++;last=SystemClock.elapsedRealtime();
                }
                int out=codec.dequeueOutputBuffer(info,in<0?5000:0);
                if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                    track=mux.addTrack(codec.getOutputFormat());mux.start();
                }else if(out>=0){
                    if(info.size>0 && (info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
                        mux.writeSampleData(track,codec.getOutputBuffer(out),info);written++;
                    }
                    codec.releaseOutputBuffer(out,false);
                    last=SystemClock.elapsedRealtime();
                    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
                }
            }
            if(written!=FRAMES)throw new IOException("Incomplete movie");
            mux.stop();
        }finally{
            frame.recycle();
            try{codec.release();}finally{if(mux!=null)mux.release();}
        }
    }
}