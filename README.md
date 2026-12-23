# Evolving pond

A website which simulates fish in a pond using the principles of natural selection. Each fish derives its decisions from a 35-number neural network which acts as its brain. The program does not tell the fish to look for food: the ones that keep turning towards it survive and pass on their behaviour.

# How to run it

This project needs a JAVA JDK of version 17 or newer. Use the command 'javac -version' to check

From this folder, run:

'''
javac -d out src/pond/*.java
java -cp out pond.PondServer
'''

NOTE: On windows write the first path in the command as 'src\pond\*.java'

Them open http://localhost:8080 to see the simulation. Press Ctrl+C in the terminal to quit the server

# Framework
 - 'src/pond' is where all of the logic is. This folder contains all of the logic for plant and creature behaviour. 'Config.java' has parameters that you can play with to alter the behaviour of the simulation. Everything here is written in java
 - 'web' is the code for the webpage. It draws what the java code sends and reports clicks. There is no logic written here, mainly just displaying what the java part gives it.

 # Hosting

 This project needs a host that can run Java because all of the simulation lives in the Java part of the program. In the host set two environment variables: 'HOST=0.0.0.0' to accept outside visitors, and 'PORT' to whatever the host asks for.

 # Additional Notes

 - Everyone who runs this project unfortunately shares the same simulation. I am working on a different version where each user can run their own simulation

- I plan to make the simulation 3D in the next iteration and make the website more educational for those learning about natural selection