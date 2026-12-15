package com.gathin.tvhome;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.text.TextUtils;
import android.view.View;
import java.util.Arrays;

/** Seven fixed-height lyric rows for the side panel, or a bottom strip for the fullscreen player. */
final class ScrollingLyricsView extends View {
 private final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG),mask=new Paint(Paint.ANTI_ALIAS_FLAG);
 private String[] lines=new String[7];
 private String song="";
 private int index=Integer.MIN_VALUE,base=0xFF79E8FF;
 private float progress,offset,fontScale=1f;
 private ValueAnimator scroll;
 private long syncBaseMs,frameMs;private float syncBaseProgress,rate,lastAmount;
 private final float fullscreenScale;
 private final Typeface boldFont=Typeface.create("sans-serif",Typeface.BOLD);
 private final Typeface normalFont=Typeface.create("sans-serif",Typeface.NORMAL);
 private int highlightColor=0xFFFFD166;
 /** side: the original centred seven-row panel. bottom-one / bottom-two: strips for the fullscreen player. */
 private String layout="side";
 /** 0 centre, 1 left, 2 right: where a line sits inside the view. */
 private int align=0;
 ScrollingLyricsView(Context c){this(c,0);}
 ScrollingLyricsView(Context c,float scale){super(c);fullscreenScale=scale;highlightColor=c.getSharedPreferences(Config.SETTINGS_NAME,0).getInt("lyrics_highlight",0xFFFFD166);if(scale>0)lines=new String[8];Arrays.fill(lines,"");setLayerType(View.LAYER_TYPE_SOFTWARE,null);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 /** Fullscreen only: side (default), bottom-one, bottom-two, plus left/centre/right alignment. */
 void setStyle(String value,String alignment){
  if("side".equals(value)||"bottom-one".equals(value)||"bottom-two".equals(value))layout=value;
  align="left".equals(alignment)?1:"right".equals(alignment)?2:0;
  invalidate();
 }
 void update(String[] next,int at,float amount,String track,int color){
  if(next==null||next.length!=7)return;
  boolean sameSong=TextUtils.equals(song,track),newRow=at!=index||!sameSong;
  if(newRow){
   if(scroll!=null)scroll.cancel();
   if(sameSong&&at==index+1){
    scroll=ValueAnimator.ofFloat(1,0);scroll.setDuration(400);
    scroll.setInterpolator(new android.view.animation.DecelerateInterpolator());
    scroll.addUpdateListener(a->{offset=(float)a.getAnimatedValue();invalidate();});scroll.start();
   }else offset=0;
  }
  if(fullscreenScale>0){
   if(newRow)lines[0]=sameSong&&at==index+1?lines[1]:"";
   System.arraycopy(next,0,lines,1,7);
  }else lines=next.clone();
  song=track;index=at;base=color;
  amount=Float.isNaN(amount)?0:Math.max(0,Math.min(1,amount));
  // The music app samples the song position every 200ms. The old code eased towards each sample
  // over 180ms, so the fill trailed the singing by roughly one character. Instead, lock onto the
  // sample and predict forward from the measured rate until the next one arrives: one float per
  // frame, no animator allocation, and 30fps later instead of the old ~60fps easing.
  long now=android.os.SystemClock.elapsedRealtime();
  if(newRow){
   if(!sameSong)rate=0;
   progress=amount;frameMs=now;syncBaseMs=now;syncBaseProgress=amount;
  }else{
   if(amount+0.02f<lastAmount){syncBaseMs=now;syncBaseProgress=amount;rate=0;}
   else if(now-syncBaseMs>=100){float measured=(amount-syncBaseProgress)/(now-syncBaseMs);if(measured>=0&&measured<=.02f)rate=measured;}
   progress=amount;frameMs=now;
  }
  lastAmount=amount;
  fontScale=Math.max(.5f,Math.min(2f,(fullscreenScale>0?DesktopMusicScreen.prefs(getContext()):getContext().getSharedPreferences(Config.SETTINGS_NAME,0)).getInt("lyrics_size",100)/100f));
  invalidate();
 }
 void clear(){Arrays.fill(lines,"");index=Integer.MIN_VALUE;stop();invalidate();}
 void stop(){if(scroll!=null)scroll.cancel();offset=0;rate=0;frameMs=0;syncBaseMs=0;}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  mask.setShader(new LinearGradient(0,0,0,h,new int[]{0x00FFFFFF,0x99FFFFFF,0xFFFFFFFF,0xFFFFFFFF,0x99FFFFFF,0x00FFFFFF},new float[]{0,.1f,.26f,.74f,.9f,1},Shader.TileMode.CLAMP));
  mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
 }
 @Override protected void onDraw(Canvas c){
  advance();
  if(fullscreenScale<=0||"side".equals(layout))drawSide(c);
  else if(index<0)return;
  else if("bottom-one".equals(layout))drawBottomOne(c);
  else drawBottomTwo(c);
  // 30fps is smooth enough for a karaoke fill and halves the software-layer redraws the old
  // 180ms easing needed. Stop completely once the line is done, hidden or detached.
  if(animating())postInvalidateDelayed(33);
 }
 private void advance(){
  long now=android.os.SystemClock.elapsedRealtime(),dt=now-frameMs;
  if(dt<=0)return;
  frameMs=now;
  if(rate>0)progress=Math.min(1f,progress+rate*dt);
 }
 private boolean animating(){return rate>0&&progress<.999f&&index>=0&&isShown()&&getWindowVisibility()==VISIBLE;}
 private void drawSide(Canvas c){
  int layer=c.saveLayer(0,0,getWidth(),getHeight(),null);
  int current=fullscreenScale>0?4:3;
  float dp=getResources().getDisplayMetrics().density,step=getHeight()/(float)lines.length;
  for(int i=0;i<lines.length;i++){
   String line=lines[i];if(TextUtils.isEmpty(line))continue;
   float size=fullscreenScale>0?(i==current?36:30)*fullscreenScale*fontScale:(i==current?17:14)*dp*fontScale;
   float centerY=(i+.5f+offset)*step;
   drawLine(c,line,size,centerY,i==current?base:0xFFD4E2EF,i==current?255:190,align,i==current,0);
  }
  c.drawRect(0,0,getWidth(),getHeight(),mask);c.restoreToCount(layer);
 }
 private void drawBottomOne(Canvas c){
  int current=fullscreenScale>0?4:3;
  float size=Math.min(getHeight()*.58f,32*fullscreenScale*fontScale);
  drawLine(c,lines[current],size,getHeight()*.70f,base,255,align,true,0);
 }
 private void drawBottomTwo(Canvas c){
  int current=fullscreenScale>0?4:3;
  boolean second=(index&1)!=0;
  int upperSlot=second?current+1:current,lowerSlot=second?current:current+1;
  String upper=upperSlot>=0?lines[upperSlot]:"",lower=lowerSlot<lines.length?lines[lowerSlot]:"";
  if(TextUtils.isEmpty(upper)&&TextUtils.isEmpty(lower))return;
  float density=getResources().getDisplayMetrics().density;
  float inset=getWidth()*.05f,available=Math.max(1f,getWidth()-2*inset),gap=density*4f;
  float upperSize=32*fullscreenScale*fontScale,lowerSize=32*fullscreenScale*fontScale;
  float upperWidth=measure(upper,upperSize,true),lowerWidth=measure(lower,lowerSize,true);
  float span=upperWidth+(TextUtils.isEmpty(lower)?0:gap+lowerWidth);
  // No font shrinking: when the pair is too wide, the lower row slides left under the upper one.
  float fit=Math.min(span,available);
  float start;
  if(align==1)start=inset;
  else if(align==2)start=Math.max(inset,getWidth()-inset-fit);
  else start=Math.max(inset,(getWidth()-fit)/2f);
  drawAt(c,upper,upperSize,start,getHeight()*.72f,base,255,!second);
  if(!TextUtils.isEmpty(lower)){
   float x=start+upperWidth+gap;
   if(x+lowerWidth>start+available)x=Math.max(start,start+available-lowerWidth);
   drawAt(c,lower,lowerSize,x,getHeight()*.90f,base,255,second);
  }
 }
 private float measure(String line,float size,boolean bold){
  if(TextUtils.isEmpty(line))return 0;
  text.setTypeface(bold?boldFont:normalFont);
  text.setTextSize(Math.max(8f,size));
  return text.measureText(line);
 }
 private void drawAt(Canvas c,String line,float size,float x,float centerY,int color,int alpha,boolean highlight){
  if(TextUtils.isEmpty(line))return;
  float density=getResources().getDisplayMetrics().density;
  text.setTypeface(boldFont);
  text.setTextSize(Math.max(8f,size));
  float width=text.measureText(line);
  float y=centerY-(text.ascent()+text.descent())/2f;
  text.setColor(color);text.setAlpha(alpha);text.setShadowLayer(2*density,0,density,0xCC000000);
  c.drawText(line,x,y,text);
  if(highlight&&progress>0){
   float chars=line.length()*progress;int at=Math.min(line.length(),(int)chars);
   float completed=text.measureText(line,0,at);
   if(at<line.length())completed+=text.measureText(line,at,at+1)*(chars-at);
   int save=c.save();c.clipRect(x,y+text.ascent()-density,x+completed,y+text.descent()+density);
   text.setColor(highlightColor);text.setAlpha(255);
   c.drawText(line,x,y,text);c.restoreToCount(save);
  }
 }
 private float dp(){return getResources().getDisplayMetrics().density;}
 private void drawLine(Canvas c,String line,float size,float centerY,int color,int alpha,int alignMode,boolean highlight,float shift){
  if(TextUtils.isEmpty(line))return;
  text.setTypeface(highlight?boldFont:normalFont);
  text.setTextSize(Math.max(8f,size));
  float inset=getWidth()*.01f;
  float max=getWidth()-2*inset,width=text.measureText(line);
  if(width>max&&width>0){text.setTextSize(text.getTextSize()*max/width);width=max;}
  float x;
  // Left/right keep the chosen side but drift towards the centre by line length, so
  // consecutive lines do not share one hard edge (the centre mode gets this for free).
  float drift=(max-width)*.18f;
  if(alignMode==1)x=inset+drift;
  else if(alignMode==2)x=getWidth()-width-inset-drift;
  else x=(getWidth()-width)/2f;
  if(shift!=0)x=Math.max(inset,Math.min(getWidth()-width-inset,x+shift));
  float y=centerY-(text.ascent()+text.descent())/2f;
  text.setColor(color);text.setAlpha(alpha);text.setShadowLayer(2*dp(),0,dp(),0xCC000000);
  c.drawText(line,x,y,text);
  if(highlight&&progress>0){
   float chars=line.length()*progress;int at=Math.min(line.length(),(int)chars);
   float completed=text.measureText(line,0,at);
   if(at<line.length())completed+=text.measureText(line,at,at+1)*(chars-at);
   int save=c.save();c.clipRect(x,y+text.ascent()-dp(),x+completed,y+text.descent()+dp());
   text.setColor(highlightColor);text.setAlpha(255);
   c.drawText(line,x,y,text);c.restoreToCount(save);
  }
 }
 @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
}
