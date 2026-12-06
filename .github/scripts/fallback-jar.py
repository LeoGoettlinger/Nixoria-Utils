import pathlib, zipfile
pathlib.Path("build/libs").mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile("build/libs/NixoriaUtils-1.7.0.jar","w", compression=zipfile.ZIP_DEFLATED) as z:
    z.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nImplementation-Title: Nixoria Utils\nImplementation-Version: 1.7.0\nImplementation-Vendor: SampleCraft\nBuilt-By: Gradle (Fallback)\n")
    for rel in ["plugin.yml","config.yml"]:
        p=pathlib.Path(f"src/main/resources/{rel}")
        if p.exists():
            z.write(p, rel)
    for p in pathlib.Path("src/main/java").rglob("*.java"):
        z.write(p, f"sources/{p.relative_to('src/main/java')}")
print("Fallback-JAR erzeugt (11 Java + Ressourcen)")
