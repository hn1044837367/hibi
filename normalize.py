import zipfile,os
with zipfile.ZipFile('base.apk') as z,zipfile.ZipFile('fixed.apk','w') as out:
 for i in z.infolist():out.writestr(i.orig_filename.replace('\\','/'),z.read(i),compress_type=i.compress_type)
os.replace('fixed.apk','base.apk')
