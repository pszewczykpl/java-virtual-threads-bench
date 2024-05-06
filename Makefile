.PHONY: build test run clean

OUT_MAIN := out/main
OUT_TEST := out/test

build:
	mkdir -p $(OUT_MAIN)
	javac --release 21 -d $(OUT_MAIN) $$(find src/main/java -name '*.java')

test: build
	mkdir -p $(OUT_TEST)
	javac --release 21 -cp $(OUT_MAIN) -d $(OUT_TEST) $$(find src/test/java -name '*.java')
	java -cp $(OUT_MAIN):$(OUT_TEST) dev.pszewczyk.vthreads.BenchmarkTestSuite

run: build
	java -cp $(OUT_MAIN) dev.pszewczyk.vthreads.Main --mode io --tasks 200 --delay-ms 25 --pool-size 16 --format markdown

clean:
	rm -rf out
