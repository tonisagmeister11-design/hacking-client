package net.glowcube.client.matrix;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Binaeres Protokoll des Matrix-Hacks. Dasselbe Format spricht der eingebaute Server
 * (eigene Welt) und das AdminField-Plugin (Paper). Kanal: adminfield:matrix
 */
public final class MatrixProtokoll {
   public static final String KANAL = "adminfield:matrix";
   public static final int VERSION = 1;

   // Client -> Server
   public static final byte C_HALLO = 1;
   public static final byte C_OEFFNEN = 2;
   public static final byte C_SCHLIESSEN = 3;
   public static final byte C_SPIELER = 4;
   public static final byte C_KARTE = 5;
   public static final byte C_AKTION = 6;
   public static final byte C_EINFRIEREN = 7;

   // Server -> Client
   public static final byte S_STATUS = 1;
   public static final byte S_SPIELER = 4;
   public static final byte S_KARTE = 5;
   public static final byte S_MELDUNG = 6;
   public static final byte S_EFFEKT = 7;

   /** Werkzeuge der Karte. */
   public static final byte W_SCHWERT = 1;
   public static final byte W_BLOCK = 2;
   public static final byte W_TNT = 3;
   public static final byte W_ABTRAGEN = 4;
   public static final byte W_ANHEBEN = 5;
   public static final byte W_BLITZ = 6;
   public static final byte W_TELEPORT = 7;
   public static final byte W_HOLEN = 8;

   /** Grenzen - der Server prueft sie noch einmal selbst. */
   public static final int MAX_RADIUS = 32;
   public static final int MAX_RADIUS_ANHEBEN = 10;
   public static final int MAX_CHUNKS_PRO_ANFRAGE = 16;

   private MatrixProtokoll() {
   }

   public static final class Schreiber {
      private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      private final DataOutputStream out = new DataOutputStream(this.bytes);

      public Schreiber(byte typ) {
         this.b(typ);
      }

      public Schreiber b(int v) {
         try { this.out.writeByte(v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public Schreiber bool(boolean v) {
         try { this.out.writeBoolean(v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public Schreiber i(int v) {
         try { this.out.writeInt(v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public Schreiber s(short v) {
         try { this.out.writeShort(v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public Schreiber f(float v) {
         try { this.out.writeFloat(v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public Schreiber d(double v) {
         try { this.out.writeDouble(v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public Schreiber t(String v) {
         try { this.out.writeUTF(v == null ? "" : v); } catch (IOException e) { throw new UncheckedIOException(e); }
         return this;
      }

      public byte[] fertig() {
         return this.bytes.toByteArray();
      }
   }

   public static final class Leser {
      private final DataInputStream in;
      public final byte typ;

      public Leser(byte[] daten) throws IOException {
         this.in = new DataInputStream(new ByteArrayInputStream(daten));
         this.typ = this.in.readByte();
      }

      public int b() throws IOException { return this.in.readByte(); }
      public boolean bool() throws IOException { return this.in.readBoolean(); }
      public int i() throws IOException { return this.in.readInt(); }
      public short s() throws IOException { return this.in.readShort(); }
      public float f() throws IOException { return this.in.readFloat(); }
      public double d() throws IOException { return this.in.readDouble(); }
      public String t() throws IOException { return this.in.readUTF(); }
   }
}
