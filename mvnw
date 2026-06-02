#!/bin/sh
# ----------------------------------------------------------------------------
# Maven Start Up Batch script
# ----------------------------------------------------------------------------

if [ -z "$JAVA_HOME" ] ; then
  JAVACMD=`which java`
  if [ -z "$JAVACMD" ] ; then
    echo "Error: JAVA_HOME is not set and no 'java' command could be found." >&2
    exit 1
  fi
else
  JAVACMD="$JAVA_HOME/bin/java"
fi

BASE_DIR=$(cd "$(dirname "$0")" && pwd)
MAVEN_PROJECTBASEDIR="$BASE_DIR"
MAVEN_WRAPPER_PROPERTIES="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.properties"
MAVEN_WRAPPER_JAR="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.jar"

DISTRIBUTION_URL=$(grep "distributionUrl" "$MAVEN_WRAPPER_PROPERTIES" | sed 's/distributionUrl=//')
MAVEN_VERSION=$(echo "$DISTRIBUTION_URL" | sed 's/.*apache-maven-\([0-9.]*\)-.*/\1/')

MAVEN_HOME="$HOME/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}-bin/*/apache-maven-${MAVEN_VERSION}"

if ls $MAVEN_HOME/bin/mvn >/dev/null 2>&1; then
  MAVEN_CMD=$(ls $MAVEN_HOME/bin/mvn | head -1)
  exec "$MAVEN_CMD" "$@"
else
  echo "Downloading Apache Maven ${MAVEN_VERSION}..."
  DOWNLOAD_DIR=$(mktemp -d)
  DIST_DIR="$HOME/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}-bin"
  mkdir -p "$DIST_DIR"
  
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DISTRIBUTION_URL" -o "$DOWNLOAD_DIR/maven.zip"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$DISTRIBUTION_URL" -O "$DOWNLOAD_DIR/maven.zip"
  else
    echo "Error: Neither curl nor wget found." >&2
    exit 1
  fi
  
  unzip -q "$DOWNLOAD_DIR/maven.zip" -d "$DIST_DIR"
  rm -rf "$DOWNLOAD_DIR"
  exec "$DIST_DIR/apache-maven-${MAVEN_VERSION}/bin/mvn" "$@"
fi
