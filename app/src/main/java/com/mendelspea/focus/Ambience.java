package com.mendelspea.focus;

import android.media.*;
import java.util.Random;

/** Locally synthesized ambience. No media files, downloads or microphone use. */
final class Ambience {
    private AudioTrack track;
    void start(int mode){
        stop();if(mode<1||mode>6)return;
        try{
            int rate=22050,n=rate*8;short[] samples=new short[n];
            Random random=new Random(1627);double brown=0,low=0;
            for(int i=0;i<n;i++){
                double white=random.nextDouble()*2-1;double value;
                brown=Math.max(-1,Math.min(1,brown*.985+white*.055));low=low*.8+white*.2;
                if(mode==1)value=white*.27+low*.32;
                else if(mode==2)value=brown*.8;
                else if(mode==3)value=low*.65+Math.sin(2*Math.PI*55*i/rate)*.10;
                else if(mode==4)value=(low*.63+brown*.72)*(.63-.37*Math.cos(2*Math.PI*i/n));
                else if(mode==5)value=white*.30;
                else value=brown*.46+low*.42+(.045+.035*Math.sin(2*Math.PI*i/n))*Math.sin(2*Math.PI*93*i/rate);
                // Short fades reduce boundary clicks in the repeating buffer.
                double fade=Math.min(1,Math.min(i,n-1-i)/220.0);
                samples[i]=(short)(Math.max(-1,Math.min(1,value))*7000*fade);
            }
            AudioTrack t=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(n*2).setTransferMode(AudioTrack.MODE_STATIC).build();
            track=t;
            if(t.getState()==AudioTrack.STATE_UNINITIALIZED||t.write(samples,0,n)!=n||t.getState()!=AudioTrack.STATE_INITIALIZED||t.setLoopPoints(0,n,-1)!=AudioTrack.SUCCESS){stop();return;}
            t.play();
        }catch(RuntimeException ignored){stop();}
    }
    void volume(float gain){
        if(track!=null)try{track.setVolume(gain);}catch(IllegalStateException ignored){}
    }
    void stop(){AudioTrack t=track;track=null;if(t!=null){try{t.stop();}catch(RuntimeException ignored){}try{t.release();}catch(RuntimeException ignored){}}}
}
