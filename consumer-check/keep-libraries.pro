# Keep every library class, so R8 has to resolve all they reference, not only what ConsumerActivity reaches.
-keep class io.github.tutushubham.** { *; }
