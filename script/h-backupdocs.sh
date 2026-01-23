#/bin/bash

WORK_DIR_BASE=$HOME/workdir
WORK_DIR=$WORK_DIR_BASE/4backup

BACKUP_DIR_BASE=$HOME/SynologyDrive
BACKUP_DIR_REL=Documents

rm -rf $WORK_DIR
mkdir -p $WORK_DIR

echo "Step 1: Compressing and encrypting documents"

tar zcf -  -C $BACKUP_DIR_BASE $BACKUP_DIR_REL | gpg --encrypt -r pawel.rogoza@gmail.com | gsplit --bytes=100MB - $WORK_DIR/doc-backup.tar.gz.gpg.

ONEDRIVE_DIR=$HOME/OneDrive/Backup
NEXT_BACKUP_DIR=`cat $ONEDRIVE_DIR/next.txt`

echo "Step 2: Moving to OneDrive directory"

NEXT_IS_RED=0
DEST_DIR=$ONEDRIVE_DIR/red

if [[ "$NEXT_BACKUP_DIR" == "blue" ]] ; then
    DEST_DIR=$ONEDRIVE_DIR/blue
    NEXT_IS_RED=1
fi

echo "Saving backup to ${DEST_DIR}.."

mkdir -p $DEST_DIR
rm -f $DEST_DIR/*

mv $WORK_DIR/* $DEST_DIR

echo Calculating md5 sum of the copied backup
MD5SUM=`cat $DEST_DIR/doc-backup.tar.gz.gpg.* | md5sum`
echo "Backup made successfully on `date`" > $DEST_DIR/backup-info.txt
echo "MD5 sum: $MD5SUM" >> $DEST_DIR/backup-info.txt

if [ "$NEXT_IS_RED" -eq "1" ] ; then
  echo "red" > $ONEDRIVE_DIR/next.txt
else 
  echo "blue" > $ONEDRIVE_DIR/next.txt
fi

echo "Next backup is to be stored in.. `cat $ONEDRIVE_DIR/next.txt`"

rm -r $WORK_DIR
