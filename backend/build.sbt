ThisBuild / scalaVersion := "3.3.5"
ThisBuild / organization := "com.etpm"
ThisBuild / version      := "1.0.0-SNAPSHOT"

lazy val root = (project in file("."))
  .enablePlugins(PlayScala)
  .settings(
    name := "employee-task-mgmt-api",
    scalacOptions ++= Seq(
      "-feature"
    ),
    libraryDependencies ++= Seq(
      guice,
      jdbc,
      evolutions,
      "org.postgresql"          % "postgresql"         % "42.7.15",
      "org.playframework.anorm" %% "anorm"             % "3.1.0",
      "de.mkammerer"            % "argon2-jvm"         % "2.12",
      "io.jsonwebtoken"         % "jjwt-api"           % "0.13.0",
      "io.jsonwebtoken"         % "jjwt-impl"          % "0.13.0" % Runtime,
      "io.jsonwebtoken"         % "jjwt-jackson"       % "0.13.0" % Runtime,
      "io.lettuce"              % "lettuce-core"       % "7.9.0.RELEASE",
      "org.scalatestplus.play"  %% "scalatestplus-play" % "7.0.2" % Test
    ),
    Test / fork := true,
    Test / parallelExecution := false,
    Test / javaOptions += "-Dconfig.file=conf/application.test.conf"
  )
