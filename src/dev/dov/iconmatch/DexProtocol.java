package dev.dov.iconmatch;

import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.zip.*;

/** Reads the installed client's AIDL constants as data, without loading vendor executable code. */
public final class DexProtocol {
    private static final String API="Lcom/samsung/android/thememanager/IThemeManager;", STUB="Lcom/samsung/android/thememanager/IThemeManager$Stub;";
    public static final class Codes { public final int add,refresh; Codes(int add,int refresh){this.add=add;this.refresh=refresh;} }
    public static Codes discover(File apk)throws Exception{
        try(ZipFile zip=new ZipFile(apk)){
            Enumeration<? extends ZipEntry> entries=zip.entries();
            while(entries.hasMoreElements()){
                ZipEntry entry=entries.nextElement();if(!entry.getName().matches("classes[0-9]*\\.dex"))continue;
                if(entry.getSize()<112||entry.getSize()>64*1024*1024)throw new IOException("Unexpected Theme Park DEX size.");
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                try(InputStream in=zip.getInputStream(entry)){byte[] buffer=new byte[32768];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>64*1024*1024)throw new IOException("Theme Park DEX is too large.");out.write(buffer,0,n);}}
                Codes codes=new Reader(out.toByteArray()).find();if(codes!=null)return codes;
            }
        }
        throw new IOException("Installed Theme Park does not expose a compatible icon protocol.");
    }
    private static final class Reader{
        final byte[] data;final ByteBuffer b;final int strings,types,fields,methods,protos,classes;final Map<Integer,String> cache=new HashMap<>();
        Reader(byte[] data)throws Exception{
            this.data=data;b=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            if(data.length<112||data[0]!='d'||data[1]!='e'||data[2]!='x'||data[3]!='\n'||u32(32)!=data.length||u32(40)!=0x12345678)throw new IOException("Unsupported DEX format.");
            strings=u32(60);types=u32(68);protos=u32(76);fields=u32(84);methods=u32(92);classes=u32(100);
        }
        int u32(int off)throws IOException{if(off<0||off>data.length-4)throw new IOException("DEX offset out of range.");int value=b.getInt(off);if(value<0)throw new IOException("Oversized DEX value.");return value;}
        int u16(int off)throws IOException{if(off<0||off>data.length-2)throw new IOException("DEX offset out of range.");return b.getShort(off)&65535;}
        String string(int index)throws Exception{
            if(index<0||index>=u32(56))throw new IOException("Invalid DEX string index.");
            if(cache.containsKey(index))return cache.get(index);
            Position p=new Position(u32(strings+4*index));uleb(p);int start=p.offset;
            while(p.offset<data.length&&data[p.offset]!=0)p.offset++;
            if(p.offset>=data.length)throw new IOException("Unterminated DEX string.");
            String value=new String(data,start,p.offset-start,"UTF-8");cache.put(index,value);return value;
        }
        String type(int index)throws Exception{if(index<0||index>=u32(64))throw new IOException("Invalid DEX type.");return string(u32(types+4*index));}
        String field(int index)throws Exception{if(index<0||index>=u32(80))throw new IOException("Invalid DEX field.");return string(u32(fields+8*index+4));}
        int uleb(Position p)throws IOException{
            int value=0,shift=0;
            for(int i=0;i<5;i++){if(p.offset<0||p.offset>=data.length)throw new IOException("Invalid DEX variable integer.");int next=data[p.offset++]&255;if(i==4&&(next&0xf0)!=0)throw new IOException("DEX variable integer overflow.");value|=(next&127)<<shift;if((next&128)==0){if(value<0)throw new IOException("Oversized DEX integer.");return value;}shift+=7;}
            throw new IOException("Invalid DEX variable integer.");
        }
        Integer value(Position p,int depth)throws Exception{
            if(depth>16||p.offset<0||p.offset>=data.length)throw new IOException("Invalid DEX encoded value.");
            int head=data[p.offset++]&255,kind=head&31,size=(head>>5)+1;
            if(kind==0x1e||kind==0x1f)return null;
            if(kind==0x1c){int count=uleb(p);if(count>8192)throw new IOException("DEX array too large.");for(int i=0;i<count;i++)value(p,depth+1);return null;}
            if(kind==0x1d){uleb(p);int count=uleb(p);if(count>8192)throw new IOException("DEX annotation too large.");for(int i=0;i<count;i++){uleb(p);value(p,depth+1);}return null;}
            if(p.offset>data.length-size)throw new IOException("Truncated DEX value.");
            long raw=0;for(int i=0;i<size;i++)raw|=(long)(data[p.offset++]&255)<<(8*i);
            if(kind==4&&size<=4){int result=(int)raw;if(size<4&&(result&(1<<(size*8-1)))!=0)result|=-1<<(size*8);return result;}
            return null;
        }
        boolean signature(String wanted,String descriptor)throws Exception{
            int count=u32(88);
            for(int i=0;i<count;i++){
                int off=methods+i*8;if(!type(u16(off)).equals(API)||!string(u32(off+4)).equals(wanted))continue;
                int proto=u16(off+2);if(proto>=u32(72))throw new IOException("Invalid DEX prototype.");int po=protos+12*proto;
                StringBuilder sig=new StringBuilder("(");int params=u32(po+8);
                if(params!=0){int n=u32(params);if(n>64)throw new IOException("DEX prototype too large.");for(int j=0;j<n;j++)sig.append(type(u16(params+4+2*j)));}
                sig.append(')').append(type(u32(po+4)));if(sig.toString().equals(descriptor))return true;
            }
            return false;
        }
        Codes find()throws Exception{
            for(int i=0;i<u32(96);i++){
                int off=classes+i*32;if(!STUB.equals(type(u32(off))))continue;
                int classData=u32(off+24),staticValues=u32(off+28);if(classData==0||staticValues==0)return null;
                Position p=new Position(classData);int count=uleb(p);uleb(p);uleb(p);uleb(p);
                if(count>8192)throw new IOException("Too many DEX static fields.");String[] names=new String[count];int fieldIndex=0;
                for(int j=0;j<count;j++){fieldIndex+=uleb(p);uleb(p);names[j]=field(fieldIndex);}
                Position values=new Position(staticValues);int n=uleb(values);if(n>count)throw new IOException("Invalid DEX static values.");int add=0,refresh=0;
                for(int j=0;j<n;j++){
                    Integer v=value(values,0);if(v==null)continue;
                    if(names[j].equals("TRANSACTION_addIconForThemePark"))add=v;
                    if(names[j].equals("TRANSACTION_updateConfiguration"))refresh=v;
                }
                if(add<=0||refresh<=0||add>1024||refresh>1024||add==refresh)throw new IOException("Incompatible Samsung icon transaction numbers.");
                if(!signature("addIconForThemePark","(Ljava/lang/String;Ljava/lang/String;Landroid/graphics/Bitmap;)V")||!signature("updateConfiguration","(Z)V"))throw new IOException("Samsung icon method signatures changed.");
                return new Codes(add,refresh);
            }
            return null;
        }
    }
    private static final class Position{int offset;Position(int offset){this.offset=offset;}}
}
