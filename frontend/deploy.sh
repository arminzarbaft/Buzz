#!/usr/bin/env bash

# deploy script for the web front-end

# This file is responsible for preprocessing all TypeScript files, making sure
# all dependencies are up-to-date, and copying all necessary files into the
# web deploy directory.

# This is the resource folder where maven expects to find our files
TARGETFOLDER="../backend/src/main/resources"

# This is the folder that we used when configuring Javalin in Javalin.create()
WEBFOLDERNAME="public"

# Todo-app folder name
TODOAPP="todo-app"

# step 1: make sure we have someplace to put everything.  We will delete the
#         old folder tree, and then make it from scratch
printf -- '-%0.s' {1..70}; printf "\n"
echo "deleting ${TARGETFOLDER} and creating an empty ${TARGETFOLDER}/${WEBFOLDERNAME}"
rm -rf "${TARGETFOLDER}"
mkdir -p "${TARGETFOLDER}"/"${WEBFOLDERNAME}"

# there are many more steps to be done.  For now, we will just copy an HTML file
printf -- '-%0.s' {1..70}; printf "\n"
echo "copying index_simple.html to ${TARGETFOLDER}/${WEBFOLDERNAME}/index.html"
cp index_simple.html "${TARGETFOLDER}"/"${WEBFOLDERNAME}"/index.html

# step 2: update our npm dependencies
printf -- '-%0.s' {1..70}; printf "\n"
echo "updating npm dependencies"
npm update

# # step 3: pull in the todo-app, for fun
# printf -- '-%0.s' {1..70}; printf "\n"
# echo "copying ${TODOAPP} source files to ${TARGETFOLDER}/${WEBFOLDERNAME}/${TODOAPP}"
# cp -r "${TODOAPP}" "${TARGETFOLDER}"/"${WEBFOLDERNAME}"/"${TODOAPP}"

# step 4: compile TypeScript files
printf -- '-%0.s' {1..70}; printf "\n"
echo "compiling app.ts and putting in ${TARGETFOLDER}/${WEBFOLDERNAME}/app.js"
./node_modules/typescript/bin/tsc ./app.ts --lib "es2016,dom" --target es5 --strict --outFile "${TARGETFOLDER}"/"${WEBFOLDERNAME}"/app.js

# step 5: copy over app.css 
printf -- '-%0.s' {1..70}; printf "\n"
echo "copying app.css to $TARGETFOLDER/$WEBFOLDERNAME"
cp ./app.css "${TARGETFOLDER}"/"${WEBFOLDERNAME}"

# step N: set up Jasmine
printf -- '-%0.s' {1..70}; printf "\n"
echo "Setting up Jasmine for unit tests"
node_modules/typescript/bin/tsc apptest.ts --lib "es2016,dom" --target es5 --strict --outFile "${TARGETFOLDER}"/"${WEBFOLDERNAME}"/apptest.js
cp spec_runner.html "${TARGETFOLDER}"/"${WEBFOLDERNAME}"
cp node_modules/jasmine-core/lib/jasmine-core/*.css "${TARGETFOLDER}"/"${WEBFOLDERNAME}"
cp node_modules/jasmine-core/lib/jasmine-core/*.js "${TARGETFOLDER}"/"${WEBFOLDERNAME}"


