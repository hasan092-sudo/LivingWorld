package com.shahriar.livingworld;
import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Minimal FileProvider for one-tap update install (no androidx needed). */
public class UpdateFileProvider extends ContentProvider {
    public boolean onCreate(){ return true; }
    private File file(Uri u){ return new File(getContext().getCacheDir(),u.getLastPathSegment()); }
    public ParcelFileDescriptor openFile(Uri u,String mode) throws FileNotFoundException{
        return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri u,String[] proj,String s,String[] a,String sort){
        File f=file(u); MatrixCursor c=new MatrixCursor(
            new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});
        c.addRow(new Object[]{f.getName(),f.length()}); return c;
    }
    public String getType(Uri u){ return "application/vnd.android.package-archive"; }
    public Uri insert(Uri u,ContentValues v){ return null; }
    public int delete(Uri u,String s,String[] a){ return 0; }
    public int update(Uri u,ContentValues v,String s,String[] a){ return 0; }
}
