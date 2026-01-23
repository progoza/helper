
unameOut="$(uname -s)"
case "${unameOut}" in
    Linux*)     machine=Linux;;
    Darwin*)    machine=Mac;;
    *)          machine="UNKNOWN:${unameOut}"
esac
echo "Detected os: ${machine}"

if [ ${machine} == "Linux" ] ; then
 echo "for LINUX: compiling and installing rentcalc"
 mvn clean install

 mkdir -p ~/.local/bin/jar
 cp ./target/helper-1.0-SNAPSHOT.jar ~/.local/bin/jar/helper.jar

 rm -rf ~/.local/bin/jar/helper-libs
 mkdir ~/.local/bin/jar/helper-libs
 cp ./target/libs/jackson-*.jar ~/.local/bin/jar/helper-libs
 cp ./target/libs/apiguardian-api-*.jar ~/.local/bin/jar/helper-libs

 cp ./script/h-rentcalc.sh ~/.local/bin/

 chmod u+x ~/.local/bin/h-rentcalc.sh
 echo "App installed in ~/.local/bin/h-rentcalc.sh" 
fi

if [ ${machine} == "Mac" ] ; then 
 echo "for MacOS: installing backupdocs"
 cp ./script/h-backupdocs.sh ~/.local/bin/

 chmod u+x ~/.local/bin/h-backupdocs.sh
fi
