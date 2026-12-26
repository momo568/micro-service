# PyMySQL remplace le driver MySQLdb (pas de compilation C necessaire)
import pymysql  # pilote MySQL écrit en Python

pymysql.install_as_MySQLdb()  # fait croire à Django que c'est le pilote normal
