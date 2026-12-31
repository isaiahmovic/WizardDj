package com.wizard.dj;
import android.content.Context;
import android.media.*;
import android.net.Uri;
import ai.onnxruntime.*;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.*;
public class StemSeparator{
 public interface Progress{void on(String s,int pct);}
 static final int SEG=343980,SR=44100;
 static final String URL="https://huggingface.co/StemSplitio/htdemucs-onnx/resolve/main/htdemucs_fp16weights.onnx";
 public static File[] separate(Context c,Uri uri,File outDir,Progress pr)throws Exception{
  File model=ensureModel(c,pr);
  pr.on("Decoding song",2);
  float[][] mix=decode(c,uri);
  int n=mix[0].length;
  double mean=0;for(int i=0;i<n;i++)mean+=(mix[0][i]+mix[1][i])*0.5;
  mean/=n;double var=0;
  for(int i=0;i<n;i++){double m=(mix[0][i]+mix[1][i])*0.5-mean;var+=m*m;}
  double std=Math.sqrt(var/n)+1e-8;
  outDir.mkdirs();
  RandomAccessFile[] raw=new RandomAccessFile[4];
  for(int s=0;s<4;s++){File f=new File(outDir,"raw"+s);if(f.exists())f.delete();raw[s]=new RandomAccessFile(f,"rw");raw[s].setLength((long)n*8);}
  File wf=new File(outDir,"raww");if(wf.exists())wf.delete();
  RandomAccessFile wraw=new RandomAccessFile(wf,"rw");wraw.setLength((long)n*4);
  pr.on("Loading model",5);
  OrtEnvironment env=OrtEnvironment.getEnvironment();
  OrtSession.SessionOptions opt=new OrtSession.SessionOptions();
  opt.setIntraOpNumThreads(4);opt.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
  OrtSession ses=env.createSession(model.getAbsolutePath(),opt);
  int stride=SEG*3/4;
  List<Integer> starts=new ArrayList<>();
  if(n<=SEG)starts.add(0);else{for(int s=0;s+SEG<n;s+=stride)starts.add(s);starts.add(n-SEG);}
  float[] in=new float[2*SEG];
  for(int ci=0;ci<starts.size();ci++){
   int start=starts.get(ci);
   Arrays.fill(in,0);
   int len=Math.min(SEG,n-start);
   for(int ch=0;ch<2;ch++)for(int i=0;i<len;i++)in[ch*SEG+i]=(float)((mix[ch][start+i]-mean)/std);
   OnnxTensor t=OnnxTensor.createTensor(env,FloatBuffer.wrap(in),new long[]{1,2,SEG});
   OrtSession.Result r=ses.run(Collections.singletonMap("mix",t));
   float[][][][] out=(float[][][][])r.get(0).getValue();
   for(int i=0;i<len;i++){
    double w=0.5-0.5*Math.cos(2*Math.PI*i/(SEG-1));if(w<0.001)w=0.001;
    wraw.seek((long)(start+i)*4);float ow=wraw.readFloat();
    wraw.seek((long)(start+i)*4);wraw.writeFloat(ow+(float)w);
    for(int s=0;s<4;s++){
     raw[s].seek((long)(start+i)*8);
     float a=raw[s].readFloat(),b=raw[s].readFloat();
     raw[s].seek((long)(start+i)*8);
     raw[s].writeFloat(a+(float)(out[0][s][0][i]*w));
     raw[s].writeFloat(b+(float)(out[0][s][1][i]*w));
    }
   }
   t.close();r.close();
   pr.on("Separating "+(ci+1)+"/"+starts.size(),5+85*(ci+1)/starts.size());
  }
  ses.close();mix=null;
  String[] names={"drums.wav","bass.wav","other.wav","vocals.wav"};
  File[] files=new File[4];
  for(int s=0;s<4;s++){
   pr.on("Writing "+names[s],92+s*2);
   files[s]=new File(outDir,names[s]);
   writeWav(files[s],raw[s],wraw,n,mean,std);
   raw[s].close();new File(outDir,"raw"+s).delete();
  }
  wraw.close();wf.delete();
  pr.on("Done",100);
  return files;
 }
 static void writeWav(File f,RandomAccessFile raw,RandomAccessFile wraw,int n,double mean,double std)throws Exception{
  BufferedOutputStream o=new BufferedOutputStream(new FileOutputStream(f));
  int data=n*4;
  o.write("RIFF".getBytes());le(o,36+data);o.write("WAVEfmt ".getBytes());
  le(o,16);le2(o,1);le2(o,2);le(o,SR);le(o,SR*4);le2(o,4);le2(o,16);
  o.write("data".getBytes());le(o,data);
  raw.seek(0);wraw.seek(0);
  byte[] buf=new byte[8192];int bi=0;
  for(int i=0;i<n;i++){
   float w=wraw.readFloat();if(w<1e-6f)w=1e-6f;
   for(int ch=0;ch<2;ch++){
    double v=(raw.readFloat()/w)*std+mean;
    int x=(int)Math.max(-32768,Math.min(32767,v*32767));
    buf[bi++]=(byte)x;buf[bi++]=(byte)(x>>8);
    if(bi==buf.length){o.write(buf);bi=0;}
   }
  }
  if(bi>0)o.write(buf,0,bi);
  o.close();
 }
 static void le(OutputStream o,int v)throws Exception{o.write(v);o.write(v>>8);o.write(v>>16);o.write(v>>24);}
 static void le2(OutputStream o,int v)throws Exception{o.write(v);o.write(v>>8);}
 static File ensureModel(Context c,Progress pr)throws Exception{
  File f=new File(c.getFilesDir(),"htdemucs_fp16.onnx");
  if(f.exists()&&f.length()>150000000)return f;
  pr.on("Downloading model 166MB",1);
  HttpURLConnection con=(HttpURLConnection)new URL(URL).openConnection();
  con.setInstanceFollowRedirects(true);con.connect();
  long total=con.getContentLengthLong(),done=0;
  InputStream in=new BufferedInputStream(con.getInputStream());
  OutputStream o=new BufferedOutputStream(new FileOutputStream(f));
  byte[] b=new byte[65536];int r;
  while((r=in.read(b))!=-1){o.write(b,0,r);done+=r;
   if(total>0)pr.on("Downloading model "+(done/1048576)+"MB",(int)(done*4/total));}
  o.close();in.close();
  if(f.length()<150000000)throw new IOException("Model download incomplete "+f.length());
  return f;
 }
 static float[][] decode(Context c,Uri uri)throws Exception{
  MediaExtractor ex=new MediaExtractor();ex.setDataSource(c,uri,null);
  int track=-1;MediaFormat fmt=null;
  for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);
   if(f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){track=i;fmt=f;break;}}
  ex.selectTrack(track);
  MediaCodec codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
  codec.configure(fmt,null,null,0);codec.start();
  int rate=fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
  int ch=fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)?fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT):2;
  ByteArrayOutputStream pcm=new ByteArrayOutputStream();
  MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
  boolean inDone=false,outDone=false;
  while(!outDone){
   if(!inDone){int idx=codec.dequeueInputBuffer(10000);
    if(idx>=0){ByteBuffer buf=codec.getInputBuffer(idx);buf.clear();
     int size=ex.readSampleData(buf,0);
     if(size<0){codec.queueInputBuffer(idx,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inDone=true;}
     else{codec.queueInputBuffer(idx,0,size,ex.getSampleTime(),0);ex.advance();}}}
   int idx=codec.dequeueOutputBuffer(info,10000);
   if(idx>=0){
    if(info.size>0){ByteBuffer buf=codec.getOutputBuffer(idx);
     buf.position(info.offset);buf.limit(info.offset+info.size);
     byte[] a=new byte[info.size];buf.get(a);pcm.write(a);}
    codec.releaseOutputBuffer(idx,false);
    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)outDone=true;
   }else if(idx==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
    MediaFormat f=codec.getOutputFormat();
    rate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
    ch=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
   }
  }
  codec.stop();codec.release();ex.release();
  byte[] a=pcm.toByteArray();pcm=null;
  int frames=a.length/(2*ch);
  int outN=(int)((long)frames*SR/rate);
  float[][] mix=new float[2][outN];
  for(int i=0;i<outN;i++){
   double pos=(double)i*rate/SR;int p=(int)pos;double frac=pos-p;
   if(p>=frames-1){p=frames-2;frac=1;}
   for(int cc=0;cc<2;cc++){
    int src=ch==1?0:cc;
    int o1=(p*ch+src)*2,o2=((p+1)*ch+src)*2;
    double v1=((a[o1]&255)|(a[o1+1]<<8))/32768.0;
    double v2=((a[o2]&255)|(a[o2+1]<<8))/32768.0;
    mix[cc][i]=(float)(v1+(v2-v1)*frac);
   }
  }
  return mix;
 }
}
