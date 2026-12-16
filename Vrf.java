package eu.kanade.tachiyomi.extension.all.mangafireplus;
import android.util.Base64;
final class Vrf {
 static final byte[] TABLE1=Base64.decode("yINlmUNho8VYJT+ibTIP+9ESiULpVEtMOoD6U6lRE0R/xwXo/Xp9NrUgC4cw/Lmo33vUyjUE40kUoEWIr/fxfNNcq2s79ShQ5NhNrFnJ4hXPwOu/SuXzIbuTQKGFvfm08E9jvCfqAtoDqvQq3dVWPQFmJjgvkISBeXY3BgANR+yVnjGbcxZ47d6kLNfZPIayTq3/YGySb1KuVZodWp/WGNAO5pfMcpaK53Hhs0allBszaMaxuouOwdxbwgxIw6YunSsXjI05Yi0j9j4eHKfSXR8Ifo/Od+8iamRfCXTyvm7NGRGYdcQ0ywcK/u6RXhrbcCm4t2eCtrDgQVecJGkQ+A==",0);
 static final byte[] KEY1=Base64.decode("0Ec58JOY3uBzJK9m3zqIOpdlF7UFiax9DmA=",0);
 static final byte[] TABLE2=Base64.decode("IUFltCxD3Oc2cwCgkJffthaOg9cgPUb0LgW6H/VtfcF0kc5F25t+aWj6JH9VOhOaY0rAFdUxlDnl5BLNvwEJvQtP5qcw7vdb/K+chnbwnspSHT8mz5lqwz41TezG0hkO06FTjJZhsyNuFLDpD2ZZxQj/QIRcF90zpmQ7Byu483WsQqUE0C342HL+JXngRB6fRzxRyVTaKu83h7UYTJ0QMt6ixFh6S3F8gqkKwrGTL3jHNBsD45UnifK8+RGtishQV2K3rujLKEkiZxpr2dYcudFW4oFsDKhad3CLBvuyTqsCo4B7mL5IKQ1vXo/MOOvq1I1d8ar9X6Ttu5KF4fZgiA==",0);
 static final byte[] KEY2=Base64.decode("AAdjb1iPY8CiDmq9H34tKTBF8a3oDQ==",0);
 static final byte[] TABLE3=Base64.decode("NQHlu1/wVO5EmkwQymF810qqY2xG1k2obcas4Z9mCsPEIFl9pRIjFxbJ7ybMHbBckT5Ton85E0FOeHezbh/mjlEYpmpnlXOS8dgrqeq2KfxImTh1YK9y0PeMNhzA1OQzSY9brYOJq/l2QnE/hwOeZIhPixVSKIUlDb5vLcH6RWKxkIEMuP0bDwIqQ71AJJaEaMJL7A6YtyIwoRT+L5v4aZzodN/0+3nOGsfblFjgxSfPzVDjNFeNl5P26+kEC/8AHgdrpAbt3hHz3HrRN1Y6e+JHgF7ncFWnoF0y3THL1S71WgWGCa6KtSzTCCG58n68nTyj2T3Sshk7utqCtMi/ZQ==",0);
 static final byte[] KEY3=Base64.decode("DELOJgPsVaCcblDtTGMdHzM=",0);
 static String sign(String path){
 byte[] data;try{data=path.getBytes("UTF-8");}catch(Exception e){throw new IllegalStateException(e);}
 byte[][] tables={TABLE1,TABLE2,TABLE3},keys={KEY1,KEY2,KEY3};int[] iv={90,53,186};
 for(int stage=0;stage<3;stage++){
  byte[] out=new byte[data.length];int prev=iv[stage];
  for(int i=0;i<data.length;i++){prev=tables[stage][(data[i]^keys[stage][i%keys[stage].length]^prev)&255]&255;out[i]=(byte)prev;}data=out;
 }
 return Base64.encodeToString(data,11);
 }
}
