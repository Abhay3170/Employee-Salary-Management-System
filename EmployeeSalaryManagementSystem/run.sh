#!/bin/sh
# Usage: ./run.sh        (run the program)
#        ./run.sh test   (run the test cases)
cd "$(dirname "$0")" || exit 1
rm -rf out && mkdir out
javac -d out src/*.java src/*/*.java tests/TestRunner.java || exit 1
if [ "$1" = "test" ]; then java -cp "out:lib/*" TestRunner; elif [ "$1" = "gui" ]; then java -cp "out:lib/*" PayrollApp; else java -cp "out:lib/*" Main; fi
