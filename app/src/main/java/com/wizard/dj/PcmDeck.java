package com.wizard.dj;
import android.content.Context;import android.media.*;import android.net.Uri;
import java.io.*;import java.nio.*;import java.util.*;
public class PcmDeck{
 public short[] pcm;public int sampleRate=44100,channels=2,frames=0;
 public volatile double pos=0,rate=1,scratchRate=0;public volatile boolean playing=false,scratching=false,alive=false;
 float vol=1;AudioTrack track;Thread th;
 public void load(Context c,Uri uri)throws Exception{
  MediaExtractor ex=new MediaExtractor();ex.setDataSource(c,uri,null);
  int ti=-1;MediaFormat fmt=null;
  for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);
   if(f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){ti=i;fmt=f;break;}}
  if(ti<0)throw new IOException("no audio");
  ex.selectTrack(ti);sampleRate=fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
  channels=fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
  MediaCodec codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
  codec.configure(fmt,null,null,0);codec.start();
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean inDone=false,outDone=false;
  while(!outDone){
   if(!inDone){int in=codec.dequeueInputBuffer(10000);
    if(in>=0){ByteBuffer b=codec.getInputBuffer(in);int n=ex.readSampleData(b,0);
     if(n<0){codec.queueInputBuffer(in,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inDone=true;}
     else{codec.queueInputBuffer(in,0,n,ex.getSampleTime(),0);ex.advance();}}}
   int o=codec.dequeueOutputBuffer(info,10000);
   if(o>=0){ByteBuffer b=codec.getOutputBuffer(o);byte[] a=new byte[info.size];
    b.get(a);out.write(a);codec.releaseOutputBuffer(o,false);
    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)outDone=true;}
  }
  codec.stop();codec.release();ex.release();
  byte[] bytes=out.toByteArray();pcm=new short[bytes.length/2];
  ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
  frames=pcm.length/Math.max(1,channels);pos=0;makeTrack();startThread();
 }
 void makeTrack(){
  int ch=channels==1?AudioFormat.CHANNEL_OUT_MONO:AudioFormat.CHANNEL_OUT_STEREO;
  int min=AudioTrack.getMinBufferSize(sampleRate,ch,AudioFormat.ENCODING_PCM_16BIT);
  track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
   .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
   .setAudioFormat(new AudioFormat.Builder().setSampleRate(sampleRate).setChannelMask(ch)
   .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
   .setBufferSizeInBytes(Math.max(min,8192)).setTransferMode(AudioTrack.MODE_STREAM).build();
  track.setVolume(vol);
 }
 void startThread(){alive=true;th=new Thread(()->{
  short[] buf=new short[1024*channels];
  while(alive){
   if(!playing&&!scratching){try{Thread.sleep(5);}catch(Exception e){}continue;}
   double r=scratching?scratchRate:rate;if(scratching)scratchRate*=0.85;
   for(int i=0;i<1024;i++){
    long f=(long)pos;double frac=pos-f;
    for(int cch=0;cch<channels;cch++){
     double s=0;
     if(f>=0&&f<frames-1){int a=(int)f*channels+cch;
      s=pcm[a]*(1-frac)+pcm[a+channels]*frac;}
     buf[i*channels+cch]=(short)Math.max(-32768,Math.min(32767,s));
    }
    pos+=r;
    if(pos>=frames){pos=frames-1;playing=false;}
    if(pos<0)pos=0;
   }
   if(track!=null){if(track.getPlayState()!=AudioTrack.PLAYSTATE_PLAYING)track.play();
    track.write(buf,0,buf.length);}
  }});th.start();}
 public void start(){playing=true;if(track!=null)track.play();}
 public void pause(){playing=false;if(track!=null)track.pause();}
 public void startScratch(){scratching=true;if(track!=null)track.play();scratchRate=0;if(track!=null)track.play();}
public void setScratchRate(double r){scratchRate=Math.max(-4,Math.min(4,r));}
public void stopScratch(){scratching=false;scratchRate=0;if(!playing&&track!=null)track.pause();}
public boolean isPlaying(){return playing;}
 public int getCurrentPosition(){return (int)(pos*1000/sampleRate);}
 public int getDuration(){return (int)((long)frames*1000/sampleRate);}
 public void seekTo(int ms){pos=Math.max(0,Math.min(frames-1,(long)ms*sampleRate/1000));}
 public void seekTo(int ms,int m){seekTo(ms);}public void setVolume(float l,float r){vol=l;if(track!=null)track.setVolume(l);}
 public int getAudioSessionId(){return track!=null?track.getAudioSessionId():0;}
 public void stop(){playing=false;}
 public void release(){alive=false;playing=false;if(track!=null){track.stop();track.release();track=null;}}
 public float[] peaks(int n){float[] pk=new float[n];if(frames==0)return pk;
  int per=Math.max(1,frames/n);
  for(int i=0;i<n;i++){int m=0;for(int j=0;j<per;j+=16){int f=i*per+j;if(f>=frames)break;
   m=Math.max(m,Math.abs((int)pcm[f*channels]));}pk[i]=m/32768f;}return pk;}
}
